package com.onlyswapx.session.domain;

import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.user.domain.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "sessions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Session {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exchange_id", nullable = false)
    private ExchangeRequest exchange;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false)
    private User teacher;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    @Column(nullable = false)
    private String topic;

    @Column(nullable = false)
    private LocalDateTime scheduledAt;

    @Builder.Default
    private Integer durationMinutes = 60;

    @Column(nullable = false)
    private Integer creditsAmount;

    @Column(columnDefinition = "varchar(20)")
    @Enumerated(EnumType.STRING)
    private SessionStatus status;

    private LocalDateTime confirmationDeadline;

    @Builder.Default
    private Boolean teacherConfirmed = false;

    @Builder.Default
    private Boolean studentConfirmed = false;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    public enum SessionStatus {
        PROPOSED, SCHEDULED, COMPLETED, CANCELLED
    }
}
