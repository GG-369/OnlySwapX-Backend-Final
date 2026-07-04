package com.onlyswapx.user.domain;

import com.onlyswapx.exceptions.EmailNotFoundException;
import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.credit.infrastructure.CreditTransactionRepository;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.message.infrastructure.MessageRepository;
import com.onlyswapx.review.infrastructure.ReviewRepository;
import com.onlyswapx.session.infrastructure.SessionRepository;
import com.onlyswapx.skill.infrastructure.SkillRepository;
import com.onlyswapx.user.dto.UserDetailResponse;
import com.onlyswapx.user.infrastructure.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock UserRepository userRepository;
    @Mock MessageRepository messageRepository;
    @Mock ReviewRepository reviewRepository;
    @Mock CreditTransactionRepository creditTransactionRepository;
    @Mock SessionRepository sessionRepository;
    @Mock ExchangeRepository exchangeRepository;
    @Mock SkillRepository skillRepository;
    @InjectMocks UserService userService;

    private User buildUser() {
        return User.builder().id(1L).email("u@test.com")
                .password("hash").fullName("Test User")
                .creditsBalance(10).role("USER").build();
    }

    @Test
    @DisplayName("Should return user response when email found")
    void shouldReturnUserResponseWhenEmailFound() {
        when(userRepository.findByEmail("u@test.com")).thenReturn(Optional.of(buildUser()));

        UserDetailResponse resp = userService.findByEmail("u@test.com");

        assertThat(resp.getEmail()).isEqualTo("u@test.com");
        assertThat(resp.getCreditsBalance()).isEqualTo(10);
        assertThat(resp.getRole()).isEqualTo("USER");
    }

    @Test
    @DisplayName("Should throw EmailNotFoundException when email does not exist")
    void shouldThrowEmailNotFoundWhenEmailDoesNotExist() {
        when(userRepository.findByEmail("ghost@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findByEmail("ghost@test.com"))
                .isInstanceOf(EmailNotFoundException.class);
    }

    @Test
    @DisplayName("Should return user response when ID found")
    void shouldReturnUserResponseWhenIdFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(buildUser()));

        UserDetailResponse resp = userService.findById(1L);

        assertThat(resp.getId()).isEqualTo(1L);
        assertThat(resp.getFullName()).isEqualTo("Test User");
    }

    @Test
    @DisplayName("Should throw ResourceNotFound when ID not found")
    void shouldThrowResourceNotFoundWhenIdNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should return user details when username exists")
    void shouldReturnUserDetailsWhenUsernameExists() {
        when(userRepository.findByEmail("u@test.com")).thenReturn(Optional.of(buildUser()));

        var details = userService.loadUserByUsername("u@test.com");

        assertThat(details.getUsername()).isEqualTo("u@test.com");
    }
}
