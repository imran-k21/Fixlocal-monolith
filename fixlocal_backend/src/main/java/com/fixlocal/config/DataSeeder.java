package com.fixlocal.config;

import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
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
            if (email == null || email.isBlank() || password == null || password.length() < 12) {
                return; // Admin provisioning is deliberately opt-in and never exposed in public registration.
            }
            String normalizedEmail = email.trim().toLowerCase();
            if (users.existsByEmail(normalizedEmail)) return;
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
}