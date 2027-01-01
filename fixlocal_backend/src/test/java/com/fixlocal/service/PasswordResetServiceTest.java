package com.fixlocal.service;

import com.fixlocal.exception.BadRequestException;
import com.fixlocal.model.PasswordResetToken;
import com.fixlocal.model.User;
import com.fixlocal.repository.PasswordResetTokenRepository;
import com.fixlocal.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {
    @Mock private UserRepository userRepository;
    @Mock private PasswordResetTokenRepository tokenRepository;
    @Mock private MongoTemplate mongoTemplate;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private ObjectProvider<org.springframework.mail.javamail.JavaMailSender> mailSenderProvider;
    @InjectMocks private PasswordResetService service;

    @Test
    void resetPasswordRejectsMissingToken() {
        assertThrows(BadRequestException.class, () -> service.resetPassword(" ", "A-secure-password-123"));
        verifyNoInteractions(mongoTemplate, userRepository, passwordEncoder);
    }

    @Test
    void resetPasswordAtomicallyConsumesTokenAndChangesPassword() {
        PasswordResetToken token = PasswordResetToken.builder()
                .id("reset-1").userId("user-1").tokenHash("hash")
                .expiresAt(Instant.now().plusSeconds(60)).used(true).build();
        User user = User.builder().id("user-1").email("person@example.com").password("old-hash").build();
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class),
                any(FindAndModifyOptions.class), eq(PasswordResetToken.class))).thenReturn(token);
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("A-secure-password-123")).thenReturn("new-hash");

        service.resetPassword("opaque-reset-token", "A-secure-password-123");

        verify(passwordEncoder).encode("A-secure-password-123");
        verify(userRepository).save(argThat(saved -> "new-hash".equals(saved.getPassword())));
        verify(tokenRepository).deleteByUserId("user-1");
    }

    @Test
    void resetPasswordRejectsUnknownOrExpiredToken() {
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class),
                any(FindAndModifyOptions.class), eq(PasswordResetToken.class))).thenReturn(null);

        assertThrows(BadRequestException.class,
                () -> service.resetPassword("opaque-reset-token", "A-secure-password-123"));
        verifyNoInteractions(userRepository, passwordEncoder);
    }
}