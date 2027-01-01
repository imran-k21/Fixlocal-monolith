package com.fixlocal.config;

import java.util.List;
import org.bson.Document;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.fixlocal.model.Role;
import com.fixlocal.model.Testimonial;
import com.fixlocal.model.User;
import com.fixlocal.repository.TestimonialRepository;
import com.fixlocal.repository.UserRepository;

@Configuration
public class DataSeeder {
    @Bean
    CommandLineRunner seedTestimonials(TestimonialRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                List<Testimonial> seeds = List.of(
                    Testimonial.create("Maya", "Bengaluru", "Homeowner", "FixLocal helped me compare local electricians in minutes."),
                    Testimonial.create("Rohit", "Pune", "Homeowner", "Loved the live map and secure chat."),
                    Testimonial.create("Sarah", "Mumbai", "Tradesperson", "My FixLocal profile helps me receive quality leads."),
                    Testimonial.create("Imran", "Hyderabad", "Tradesperson", "FixLocal helps me manage customer bookings."),
                    Testimonial.create("Aisha", "Chennai", "Homeowner", "Booked a service in minutes."),
                    Testimonial.create("Kabir", "Delhi", "Homeowner", "Dispute tracking gave me confidence."),
                    Testimonial.create("Leela", "Kochi", "Homeowner", "Local tradespeople handled my repair."),
                    Testimonial.create("Zara", "Jaipur", "Tradesperson", "Digital tools make my business professional.")
                );
                repository.saveAll(seeds);
            }
        };
    }

    @Bean
    CommandLineRunner provisionAdmin(UserRepository users, PasswordEncoder encoder, Environment environment) {
        return args -> {
            String email = environment.getProperty("FIXLOCAL_ADMIN_EMAIL");
            String password = environment.getProperty("FIXLOCAL_ADMIN_PASSWORD");
            boolean emailConfigured = email != null && !email.isBlank();
            boolean passwordConfigured = password != null && !password.isBlank();
            if (!emailConfigured && !passwordConfigured) return;
            if (!emailConfigured || !passwordConfigured || password.length() < 12) {
                throw new IllegalStateException("Configure both FIXLOCAL_ADMIN_EMAIL and a FIXLOCAL_ADMIN_PASSWORD of at least 12 characters.");
            }

            String normalizedEmail = email.trim().toLowerCase();
            var existing = users.findByEmail(normalizedEmail);
            if (existing.isPresent()) {
                if (existing.get().getRole() != Role.ADMIN) {
                    throw new IllegalStateException("FIXLOCAL_ADMIN_EMAIL is already registered as a non-admin account. Use a dedicated admin email.");
                }
                User admin = existing.get();
                admin.setName(environment.getProperty("FIXLOCAL_ADMIN_NAME", "FixLocal Administrator"));
                admin.setPassword(encoder.encode(password));
                admin.setVerified(true);
                admin.setBlocked(false);
                users.save(admin);
                return;
            }

            User admin = User.builder()
                    .name(environment.getProperty("FIXLOCAL_ADMIN_NAME", "FixLocal Administrator"))
                    .email(normalizedEmail)
                    .password(encoder.encode(password))
                    .role(Role.ADMIN)
                    .verified(true)
                    .blocked(false)
                    .build();
            users.save(admin);
        };
    }

    @Bean
    CommandLineRunner revokePubliclyCreatedAdmins(MongoTemplate mongoTemplate, Environment environment) {
        return args -> {
            String migrationId = "2027-01-disable-unprovisioned-admin-accounts";
            Query migrationQuery = Query.query(Criteria.where("_id").is(migrationId));
            if (mongoTemplate.exists(migrationQuery, Document.class, "fixlocal_migrations")) return;

            String configuredAdminEmail = environment.getProperty("FIXLOCAL_ADMIN_EMAIL", "").trim().toLowerCase();
            Query existingAdmins = Query.query(Criteria.where("role").is(Role.ADMIN));
            if (configuredAdminEmail.isBlank() && mongoTemplate.exists(existingAdmins, User.class)) {
                throw new IllegalStateException("Set FIXLOCAL_ADMIN_EMAIL and FIXLOCAL_ADMIN_PASSWORD before startup to migrate existing admin accounts safely.");
            }

            Criteria unprovisionedAdmin = Criteria.where("role").is(Role.ADMIN);
            if (!configuredAdminEmail.isBlank()) {
                unprovisionedAdmin.and("email").ne(configuredAdminEmail);
            }
            mongoTemplate.updateMulti(
                    Query.query(unprovisionedAdmin),
                    new Update().set("role", Role.USER).set("blocked", true),
                    User.class
            );
            mongoTemplate.save(new Document("_id", migrationId), "fixlocal_migrations");
        };
    }

    @Bean
    CommandLineRunner revokeLegacyUnverifiedTradespersonFlags(MongoTemplate mongoTemplate) {
        return args -> {
            String migrationId = "2027-01-require-admin-verification-for-tradespersons";
            Query migrationQuery = Query.query(Criteria.where("_id").is(migrationId));
            if (!mongoTemplate.exists(migrationQuery, Document.class, "fixlocal_migrations")) {
                mongoTemplate.updateMulti(
                        Query.query(Criteria.where("role").is(Role.TRADESPERSON)),
                        new Update().set("verified", false),
                        User.class
                );
                mongoTemplate.save(new Document("_id", migrationId), "fixlocal_migrations");
            }
        };
    }
}
