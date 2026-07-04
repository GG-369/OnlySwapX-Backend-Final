package com.onlyswapx.credit.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class CreditBalanceResponse {
    private Long userId;
    private Integer balance;
}
