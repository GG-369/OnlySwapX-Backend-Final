package com.onlyswapx.session.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class SessionCreateRequest {
    @NotNull
    private Long exchangeId;
    private Long teacherId;
    private Long studentId;
    @NotBlank
    private String topic;
    @NotNull @Future
    private LocalDateTime scheduledAt;
    @NotNull @Min(1)
    private Integer creditsAmount;
    private Integer durationMinutes = 60;
}
