package com.onlyswapx.exchange.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ExchangeSummaryResponse {
    private Long id;
    private Long requesterId;
    private String requesterName;
    private Long receiverId;
    private String receiverName;
    private String status;
    private Long skillId;
    private String skillName;
    private LocalDateTime createdAt;
}
