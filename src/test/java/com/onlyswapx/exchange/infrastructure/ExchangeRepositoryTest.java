package com.onlyswapx.exchange.infrastructure;

import com.onlyswapx.AbstractRepositoryTest;
import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExchangeRepositoryTest extends AbstractRepositoryTest {

    @Autowired ExchangeRepository exchangeRepository;
    @Autowired UserRepository userRepository;

    private User requester;
    private User receiver;

    @BeforeEach
    void setUp() {
        exchangeRepository.deleteAll();
        userRepository.deleteAll();
        requester = userRepository.save(User.builder()
                .email("req@test.com").password("hash").fullName("Requester").build());
        receiver = userRepository.save(User.builder()
                .email("rec@test.com").password("hash").fullName("Receiver").build());
    }

    private ExchangeRequest buildExchange() {
        return ExchangeRequest.builder()
                .requester(requester).receiver(receiver).message("hi").build();
    }

    @Test
    @DisplayName("Should return exchanges when requester has exchanges")
    void shouldReturnExchangesWhenRequesterHasExchanges() {
        exchangeRepository.save(buildExchange());

        List<ExchangeRequest> result = exchangeRepository.findByRequesterIdOrReceiverId(
                requester.getId(), requester.getId(), PageRequest.of(0, 10)).getContent();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo(ExchangeRequest.ExchangeStatus.PENDING);
    }

    @Test
    @DisplayName("Should return exchanges when receiver has exchanges")
    void shouldReturnExchangesWhenReceiverHasExchanges() {
        exchangeRepository.save(buildExchange());

        List<ExchangeRequest> result = exchangeRepository.findByRequesterIdOrReceiverId(
                receiver.getId(), receiver.getId(), PageRequest.of(0, 10)).getContent();

        assertThat(result).hasSize(1);
    }

    @Test
    @DisplayName("Should return empty when user has no exchanges")
    void shouldReturnEmptyWhenUserHasNoExchanges() {
        List<ExchangeRequest> result = exchangeRepository.findByRequesterIdOrReceiverId(
                receiver.getId(), receiver.getId(), PageRequest.of(0, 10)).getContent();
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should return true when active exchange exists between users for skill")
    void shouldReturnTrueWhenActiveExchangeExistsBetweenUsersForSkill() {
        ExchangeRequest ex = buildExchange();
        ex.setSkillId(99L);
        exchangeRepository.save(ex);

        boolean exists = exchangeRepository
                .existsByRequesterIdAndReceiverIdAndSkillIdAndStatusIn(
                        requester.getId(), receiver.getId(), 99L,
                        List.of(ExchangeRequest.ExchangeStatus.PENDING, ExchangeRequest.ExchangeStatus.ACCEPTED));

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should return false when no active exchange exists between users for skill")
    void shouldReturnFalseWhenNoActiveExchangeExistsBetweenUsersForSkill() {
        boolean exists = exchangeRepository
                .existsByRequesterIdAndReceiverIdAndSkillIdAndStatusIn(
                        requester.getId(), receiver.getId(), 99L,
                        List.of(ExchangeRequest.ExchangeStatus.PENDING, ExchangeRequest.ExchangeStatus.ACCEPTED));

        assertThat(exists).isFalse();
    }
}
