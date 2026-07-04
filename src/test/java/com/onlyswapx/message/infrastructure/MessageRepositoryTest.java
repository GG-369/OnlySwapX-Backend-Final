package com.onlyswapx.message.infrastructure;

import com.onlyswapx.AbstractRepositoryTest;
import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.message.domain.Message;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MessageRepositoryTest extends AbstractRepositoryTest {

    @Autowired MessageRepository messageRepository;
    @Autowired ExchangeRepository exchangeRepository;
    @Autowired UserRepository userRepository;

    private User sender;
    private ExchangeRequest exchange;

    @BeforeEach
    void setUp() {
        messageRepository.deleteAll();
        exchangeRepository.deleteAll();
        userRepository.deleteAll();
        sender = userRepository.save(User.builder()
                .email("sender@test.com").password("hash").fullName("Sender").build());
        User receiver = userRepository.save(User.builder()
                .email("rec@test.com").password("hash").fullName("Rec").build());
        exchange = exchangeRepository.save(ExchangeRequest.builder()
                .requester(sender).receiver(receiver).message("").build());
    }

    private Message buildMessage(String content, LocalDateTime createdAt) {
        return Message.builder().exchange(exchange).sender(sender)
                .content(content).messageType(Message.MessageType.TEXT)
                .createdAt(createdAt).build();
    }

    @Test
    @DisplayName("Should return messages ordered ascending when exchange has messages")
    void shouldReturnMessagesOrderedAscendingWhenExchangeHasMessages() {
        LocalDateTime now = LocalDateTime.now();
        messageRepository.save(buildMessage("second", now.plusSeconds(2)));
        messageRepository.save(buildMessage("first", now));
        messageRepository.save(buildMessage("third", now.plusSeconds(4)));

        List<Message> result = messageRepository.findByExchangeIdOrderByCreatedAtAsc(exchange.getId());

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getContent()).isEqualTo("first");
        assertThat(result.get(2).getContent()).isEqualTo("third");
    }

    @Test
    @DisplayName("Should return empty when exchange has no messages")
    void shouldReturnEmptyWhenExchangeHasNoMessages() {
        List<Message> result = messageRepository.findByExchangeIdOrderByCreatedAtAsc(exchange.getId());
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should persist default TEXT type when message created without type")
    void shouldPersistDefaultTextTypeWhenMessageCreatedWithoutType() {
        Message saved = messageRepository.save(Message.builder()
                .exchange(exchange).sender(sender).content("hi").build());

        assertThat(saved.getMessageType()).isEqualTo(Message.MessageType.TEXT);
    }
}
