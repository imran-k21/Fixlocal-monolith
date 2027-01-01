package com.fixlocal.service;

import com.fixlocal.exception.BadRequestException;
import com.fixlocal.model.PasswordResetToken;
import com.fixlocal.model.User;
import com.fixlocal.repository.PasswordResetTokenRepository;
import com.fixlocal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordResetService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String GENERIC_RESPONSE =
            "If an account exists for that email, a password reset link will be sent shortly.";

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final MongoTemplate mongoTemplate;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${app.password-reset.frontend-url}")
    private String frontendUrl;

    @Value("${spring.mail.username:}")
    private String mailFrom;

    @Value("${spring.mail.host:}")
    private String mailHost;

    public String requestReset(String emailAddress) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null || mailHost == null || mailHost.isBlank()
                || mailFrom == null || mailFrom.isBlank()
                || frontendUrl == null || frontendUrl.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Password recovery email is not configured on this server");
        }

        Optional<User> userOptional = userRepository.findByEmail(emailAddress.trim().toLowerCase());
        if (userOptional.isEmpty()) {
            return GENERIC_RESPONSE;
        }

        User user = userOptional.get();
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        String tokenHash = sha256(rawToken);

        tokenRepository.deleteByUserId(user.getId());
        tokenRepository.save(PasswordResetToken.builder()
                .tokenHash(tokenHash)
                .userId(user.getId())
                .expiresAt(Instant.now().plus(15, ChronoUnit.MINUTES))
                .used(false)
                .build());

        String resetUrl = frontendUrl.replaceAll("/+$", "")
                + "/reset-password?token=" + rawToken;
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(user.getEmail());
        message.setSubject("Reset your FixLocal password");
        message.setText("Hello " + user.getName() + ",\n\n"
                + "Use the secure link below to reset your FixLocal password. "
                + "It expires in 15 minutes and can be used only once.\n\n"
                + resetUrl + "\n\n"
                + "If you did not request this, you can ignore this email.");
        try {
            mailSender.send(message);
        } catch (MailException ex) {
            tokenRepository.deleteByUserId(user.getId());
            log.warn("Password reset email delivery failed; reset request remains undisclosed");
        }
        return GENERIC_RESPONSE;
    }

    public void resetPassword(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new BadRequestException("This password reset link is invalid or has expired");
        }

        String tokenHash = sha256(rawToken);
        Instant now = Instant.now();
        Query query = Query.query(Criteria.where("tokenHash").is(tokenHash)
                .and("used").is(false)
                .and("expiresAt").gt(now));
        PasswordResetToken token = mongoTemplate.findAndModify(
                query,
                new Update().set("used", true),
                FindAndModifyOptions.options().returnNew(true),
                PasswordResetToken.class);

        if (token == null) {
            throw new BadRequestException("This password reset link is invalid or has expired");
        }

        User user = userRepository.findById(token.getUserId())
                .orElseThrow(() -> new BadRequestException(
                        "This password reset link is invalid or has expired"));
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        tokenRepository.deleteByUserId(user.getId());
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to process password reset token", ex);
        }
    }
}