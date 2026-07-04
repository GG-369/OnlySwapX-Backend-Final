package com.onlyswapx.credit.dto;

import com.onlyswapx.credit.domain.CreditTransaction;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class CreditTransactionResponse {
    private Long id;
    private String type;           // ESCROW_HOLD, ESCROW_RELEASE, ESCROW_REFUND, INITIAL_GRANT
    private Integer amount;
    private String description;
    private Long sessionId;
    private String sessionTopic;
    private LocalDateTime createdAt;
}