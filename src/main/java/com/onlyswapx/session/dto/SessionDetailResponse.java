package com.onlyswapx.session.dto;

import com.onlyswapx.session.domain.Session;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class SessionDetailResponse {
    private Long id;
    private Long exchangeId;
    private Long teacherId;
    private String teacherName;
    private Long studentId;
    private String studentName;
    private String topic;
    private LocalDateTime scheduledAt;
    private Integer durationMinutes;
    private Integer creditsAmount;
    private Session.SessionStatus status;
    private Boolean teacherConfirmed;
    private Boolean studentConfirmed;
}
