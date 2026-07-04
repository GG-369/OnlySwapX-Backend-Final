package com.onlyswapx.session.dto;

import com.onlyswapx.session.domain.Session;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class SessionSummaryResponse {
    private Long id;
    private Long exchangeId;
    private String topic;
    private LocalDateTime scheduledAt;
    private Integer creditsAmount;
    private Session.SessionStatus status;
    private Long createdByUserId;
    private Boolean confirmedByCurrentUser;
    private Long teacherId;
    private String teacherName;
    private Long studentId;
    private String studentName;
    private String skillName;
    private Boolean hasReviewedByCurrentUser;
}
