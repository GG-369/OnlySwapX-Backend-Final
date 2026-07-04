package com.onlyswapx.skill.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ExchangeCheckDTO {
    private boolean exists;
    private String reason;
    private String status;
}
