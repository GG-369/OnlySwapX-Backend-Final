package com.onlyswapx.user.infrastructure;

import com.onlyswapx.AbstractRepositoryTest;
import com.onlyswapx.user.domain.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

public class UserRepositoryTest extends AbstractRepositoryTest {
    @Autowired UserRepository userRepository;

    private User buildUser(String email) {
        return User.builder().email(email).password("hash").fullName("Test User").build();
    }

    @Test
    @DisplayName("Should return user when email exists")
    void shouldReturnUserWhenEmailExists() {
        userRepository.save(buildUser("repo@test.com"));
        Optional<User> found = userRepository.findByEmail("repo@test.com");
        assertThat(found).isPresent();
        assertThat(found.get().getFullName()).isEqualTo("Test User");
    }

    @Test
    @DisplayName("Should return empty when email does not exist")
    void shouldReturnEmptyWhenEmailDoesNotExist() {
        Optional<User> found = userRepository.findByEmail("nonexistent@test.com");
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should return true when email already registered")
    void shouldReturnTrueWhenEmailAlreadyRegistered() {
        userRepository.save(buildUser("exists@test.com"));
        assertThat(userRepository.existsByEmail("exists@test.com")).isTrue();
    }

    @Test
    @DisplayName("Should return false when email not registered")
    void shouldReturnFalseWhenEmailNotRegistered() {
        assertThat(userRepository.existsByEmail("ghost@test.com")).isFalse();
    }

    @Test
    @DisplayName("Should assign default credits when user created")
    void shouldAssignDefaultCreditsWhenUserCreated() {
        User saved = userRepository.save(buildUser("credits@test.com"));
        assertThat(saved.getCreditsBalance()).isEqualTo(10);
    }
}