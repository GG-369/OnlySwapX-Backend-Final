package com.onlyswapx.session.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class SessionUpdateRequest {
    private String topic;
    private LocalDateTime scheduledAt;
    private Integer creditsAmount;
    private Integer durationMinutes;
}
