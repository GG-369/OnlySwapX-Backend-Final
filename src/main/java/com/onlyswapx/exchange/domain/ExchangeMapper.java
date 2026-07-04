package com.onlyswapx.exchange.domain;

import com.onlyswapx.exchange.dto.ExchangeDetailResponse;
import com.onlyswapx.exchange.dto.ExchangeSummaryResponse;

public class ExchangeMapper {

    private ExchangeMapper() {}

    public static ExchangeSummaryResponse toSummaryResponse(ExchangeRequest exchange) {
        return ExchangeSummaryResponse.builder()
                .id(exchange.getId())
                .requesterId(exchange.getRequester().getId())
                .requesterName(exchange.getRequester().getFullName())
                .receiverId(exchange.getReceiver().getId())
                .receiverName(exchange.getReceiver().getFullName())
                .status(exchange.getStatus().name())
                .skillId(exchange.getSkillId())
                .createdAt(exchange.getCreatedAt())
                .build();
    }

    public static ExchangeSummaryResponse toSummaryResponse(ExchangeRequest exchange, String skillName) {
        return ExchangeSummaryResponse.builder()
                .id(exchange.getId())
                .requesterId(exchange.getRequester().getId())
                .requesterName(exchange.getRequester().getFullName())
                .receiverId(exchange.getReceiver().getId())
                .receiverName(exchange.getReceiver().getFullName())
                .status(exchange.getStatus().name())
                .skillId(exchange.getSkillId())
                .skillName(skillName)
                .createdAt(exchange.getCreatedAt())
                .build();
    }

    public static ExchangeDetailResponse toDetailResponse(ExchangeRequest exchange) {
        return ExchangeDetailResponse.builder()
                .id(exchange.getId())
                .requesterId(exchange.getRequester().getId())
                .requesterName(exchange.getRequester().getFullName())
                .receiverId(exchange.getReceiver().getId())
                .receiverName(exchange.getReceiver().getFullName())
                .status(exchange.getStatus())
                .message(exchange.getMessage())
                .skillId(exchange.getSkillId())
                .createdAt(exchange.getCreatedAt())
                .build();
    }

    public static ExchangeDetailResponse toDetailResponse(ExchangeRequest exchange, String skillName) {
        return ExchangeDetailResponse.builder()
                .id(exchange.getId())
                .requesterId(exchange.getRequester().getId())
                .requesterName(exchange.getRequester().getFullName())
                .receiverId(exchange.getReceiver().getId())
                .receiverName(exchange.getReceiver().getFullName())
                .status(exchange.getStatus())
                .message(exchange.getMessage())
                .skillId(exchange.getSkillId())
                .skillName(skillName)
                .createdAt(exchange.getCreatedAt())
                .build();
    }
}
