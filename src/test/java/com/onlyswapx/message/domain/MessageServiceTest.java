package com.onlyswapx.message.domain;

import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.message.dto.MessageRequest;
import com.onlyswapx.message.dto.MessageResponse;
import com.onlyswapx.message.infrastructure.MessageRepository;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessageServiceTest {

    @Mock MessageRepository messageRepository;
    @Mock ExchangeRepository exchangeRepository;
    @Mock UserRepository userRepository;

    @InjectMocks MessageService messageService;

    private User sender;
    private ExchangeRequest exchange;
    private MessageRequest request;

    @BeforeEach
    void setUp() {
        sender = User.builder().id(1L).email("sender@test.com").fullName("Sender").build();
        exchange = ExchangeRequest.builder().id(10L).build();
        request = new MessageRequest();
        request.setExchangeId(10L);
        request.setContent("Hello");
        request.setMessageType("TEXT");
    }

    @Test
    @DisplayName("Should send message when sender and exchange exist")
    void shouldSendMessageWhenSenderAndExchangeExist() {
        when(userRepository.findByEmail("sender@test.com")).thenReturn(Optional.of(sender));
        when(exchangeRepository.findById(10L)).thenReturn(Optional.of(exchange));
        when(messageRepository.save(any())).thenAnswer(i -> {
            Message m = i.getArgument(0);
            m.setId(100L);
            return m;
        });

        MessageResponse response = messageService.send("sender@test.com", request);

        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getContent()).isEqualTo("Hello");
        assertThat(response.getMessageType()).isEqualTo(Message.MessageType.TEXT);
    }

    @Test
    @DisplayName("Should throw ResourceNotFound when sender does not exist")
    void shouldThrowResourceNotFoundWhenSenderDoesNotExist() {
        when(userRepository.findByEmail("ghost@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> messageService.send("ghost@test.com", request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should throw ResourceNotFound when exchange does not exist")
    void shouldThrowResourceNotFoundWhenExchangeDoesNotExist() {
        when(userRepository.findByEmail("sender@test.com")).thenReturn(Optional.of(sender));
        when(exchangeRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> messageService.send("sender@test.com", request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should return messages ordered by creation date when exchange has messages")
    void shouldReturnMessagesOrderedByCreationDateWhenExchangeHasMessages() {
        Message m1 = Message.builder().id(1L).exchange(exchange).sender(sender)
                .content("hi").messageType(Message.MessageType.TEXT)
                .createdAt(LocalDateTime.now()).build();
        when(messageRepository.findByExchangeIdOrderByCreatedAtAsc(10L)).thenReturn(List.of(m1));

        List<MessageResponse> result = messageService.getByExchange(10L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getContent()).isEqualTo("hi");
    }
}
