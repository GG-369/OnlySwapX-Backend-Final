package com.onlyswapx.auth.domain;

import com.onlyswapx.auth.components.JwtService;
import com.onlyswapx.auth.dto.SignUpRequest;
import com.onlyswapx.auth.dto.TokenResponse;
import com.onlyswapx.credit.infrastructure.CreditTransactionRepository;
import com.onlyswapx.exceptions.DuplicateResourceException;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {
    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;
    @Mock ApplicationEventPublisher applicationEventPublisher;
    @Mock CreditTransactionRepository creditTransactionRepository;

    @InjectMocks AuthService authService;

    @Test
    @DisplayName("Should return token when sign up succeeds")
    void shouldReturnTokenWhenSignUpSucceeds() {
        SignUpRequest request = new SignUpRequest();
        request.setEmail("new@uni.edu.pe");
        request.setPassword("password123");
        request.setFullName("New User");

        when(userRepository.existsByEmail(any())).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("hashed");
        when(userRepository.save(any())).thenAnswer(i -> {
            User u = i.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(jwtService.generateToken(any(), any(), any())).thenReturn("jwt.token");
        when(jwtService.generateRefreshToken(any())).thenReturn("refresh.token");

        TokenResponse response = authService.signUp(request);

        assertThat(response.getToken()).isEqualTo("jwt.token");
        assertThat(response.getEmail()).isEqualTo("new@uni.edu.pe");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("Should throw DuplicateResourceException when email already registered")
    void shouldThrowDuplicateExceptionWhenEmailAlreadyRegistered() {
        SignUpRequest request = new SignUpRequest();
        request.setEmail("existing@uni.edu.pe");
        request.setPassword("password123");
        request.setFullName("Existing");

        when(userRepository.existsByEmail("existing@uni.edu.pe")).thenReturn(true);

        assertThatThrownBy(() -> authService.signUp(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("already registered");
    }
}
