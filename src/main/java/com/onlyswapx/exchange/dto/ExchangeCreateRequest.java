package com.onlyswapx.exchange.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ExchangeCreateRequest {
    @NotNull(message = "receiverId is required")
    private Long receiverId;
    @NotNull(message = "skillId is required")
    private Long skillId;
    private String message = "";
}
