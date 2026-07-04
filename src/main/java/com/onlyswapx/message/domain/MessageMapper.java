package com.onlyswapx.message.domain;

import com.onlyswapx.message.dto.MessageRequest;
import com.onlyswapx.message.dto.MessageResponse;
import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.user.domain.User;

public class MessageMapper {

    private MessageMapper() {}

    public static Message toEntity(MessageRequest request, User sender, ExchangeRequest exchange) {
        return Message.builder()
                .exchange(exchange)
                .sender(sender)
                .content(request.getContent())
                .messageType(Message.MessageType.valueOf(request.getMessageType()))
                .build();
    }

    public static MessageResponse toResponse(Message message) {
        return MessageResponse.builder()
                .id(message.getId())
                .exchangeId(message.getExchange().getId())
                .senderId(message.getSender().getId())
                .senderName(message.getSender().getFullName())
                .content(message.getContent())
                .messageType(message.getMessageType())
                .createdAt(message.getCreatedAt())
                .build();
    }
}
