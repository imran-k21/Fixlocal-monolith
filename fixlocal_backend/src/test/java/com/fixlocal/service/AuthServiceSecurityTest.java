package com.fixlocal.service;

import com.fixlocal.dto.RegisterRequest;
import com.fixlocal.exception.BadRequestException;
import com.fixlocal.repository.UserRepository;
import com.fixlocal.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceSecurityTest {
    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;
    @Mock UserService userService;
    @InjectMocks AuthService authService;

    @Test
    void publicRegistrationRejectsAdminRole() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Unauthorized Admin");
        request.setEmail("attacker@example.com");
        request.setPassword("StrongPassword123");
        request.setRole("ADMIN");
        when(userRepository.existsByEmail("attacker@example.com")).thenReturn(false);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Admin accounts cannot be created");
        verify(userRepository, never()).save(any());
    }
}
