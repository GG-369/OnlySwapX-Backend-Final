package com.onlyswapx.message.domain;

import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.message.dto.MessageRequest;
import com.onlyswapx.message.dto.MessageResponse;
import com.onlyswapx.message.infrastructure.MessageRepository;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;
    private final ExchangeRepository exchangeRepository;
    private final UserRepository userRepository;

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public MessageResponse send(String senderEmail, MessageRequest request) {
        User sender = userRepository.findByEmail(senderEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        ExchangeRequest exchange = exchangeRepository.findById(request.getExchangeId())
                .orElseThrow(() -> new ResourceNotFoundException("Exchange", request.getExchangeId()));

        Message message = MessageMapper.toEntity(request, sender, exchange);
        return MessageMapper.toResponse(messageRepository.save(message));
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<MessageResponse> getByExchange(Long exchangeId) {
        return messageRepository.findByExchangeIdOrderByCreatedAtAsc(exchangeId)
                .stream().map(MessageMapper::toResponse).toList();
    }
}
