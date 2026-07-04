package com.onlyswapx.exchange.dto;

import com.onlyswapx.exchange.domain.ExchangeRequest;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ExchangeDetailResponse {
    private Long id;
    private Long requesterId;
    private String requesterName;
    private Long receiverId;
    private String receiverName;
    private ExchangeRequest.ExchangeStatus status;
    private String message;
    private Long skillId;
    private String skillName;
    private LocalDateTime createdAt;
}
