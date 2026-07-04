package com.onlyswapx.session.domain;

import com.onlyswapx.session.dto.SessionCreateRequest;
import com.onlyswapx.session.dto.SessionDetailResponse;
import com.onlyswapx.session.dto.SessionSummaryResponse;
import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.user.domain.User;

public class SessionMapper {

    private SessionMapper() {}

    public static Session toEntity(SessionCreateRequest request, ExchangeRequest exchange,
                                    User teacher, User student, User createdBy) {
        return Session.builder()
                .exchange(exchange)
                .teacher(teacher)
                .student(student)
                .createdBy(createdBy)
                .topic(request.getTopic())
                .scheduledAt(request.getScheduledAt())
                .durationMinutes(request.getDurationMinutes())
                .creditsAmount(request.getCreditsAmount())
                .status(Session.SessionStatus.PROPOSED)
                .confirmationDeadline(request.getScheduledAt().plusHours(48))
                .build();
    }

    public static SessionSummaryResponse toSummaryResponse(Session session) {
        return toSummaryResponse(session, null, null, false);
    }

    public static SessionSummaryResponse toSummaryResponse(Session session, Long currentUserId) {
        return toSummaryResponse(session, currentUserId, null, false);
    }

    public static SessionSummaryResponse toSummaryResponse(Session session, Long currentUserId,
                                                            String skillName, boolean hasReviewed) {
        boolean confirmed = false;
        if (currentUserId != null) {
            boolean isTeacher = session.getTeacher().getId().equals(currentUserId);
            boolean isStudent = session.getStudent().getId().equals(currentUserId);
            confirmed = (isTeacher && Boolean.TRUE.equals(session.getTeacherConfirmed()))
                    || (isStudent && Boolean.TRUE.equals(session.getStudentConfirmed()));
        }
        return SessionSummaryResponse.builder()
                .id(session.getId())
                .exchangeId(session.getExchange().getId())
                .topic(session.getTopic())
                .scheduledAt(session.getScheduledAt())
                .creditsAmount(session.getCreditsAmount())
                .status(session.getStatus())
                .createdByUserId(session.getCreatedBy().getId())
                .confirmedByCurrentUser(confirmed)
                .teacherId(session.getTeacher().getId())
                .teacherName(session.getTeacher().getFullName())
                .studentId(session.getStudent().getId())
                .studentName(session.getStudent().getFullName())
                .skillName(skillName)
                .hasReviewedByCurrentUser(hasReviewed)
                .build();
    }

    public static SessionDetailResponse toDetailResponse(Session session) {
        return SessionDetailResponse.builder()
                .id(session.getId())
                .exchangeId(session.getExchange().getId())
                .teacherId(session.getTeacher().getId())
                .teacherName(session.getTeacher().getFullName())
                .studentId(session.getStudent().getId())
                .studentName(session.getStudent().getFullName())
                .topic(session.getTopic())
                .scheduledAt(session.getScheduledAt())
                .durationMinutes(session.getDurationMinutes())
                .creditsAmount(session.getCreditsAmount())
                .status(session.getStatus())
                .teacherConfirmed(session.getTeacherConfirmed())
                .studentConfirmed(session.getStudentConfirmed())
                .build();
    }
}
