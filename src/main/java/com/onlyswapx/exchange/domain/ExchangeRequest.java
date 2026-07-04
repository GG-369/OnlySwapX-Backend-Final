package com.onlyswapx.exchange.domain;

import com.onlyswapx.session.domain.Session;
import com.onlyswapx.user.domain.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "exchange_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExchangeRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requester_id", nullable = false)
    private User requester;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receiver_id", nullable = false)
    private User receiver;

    @OneToMany(mappedBy = "exchange", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Session> sessions = new ArrayList<>();

    // Tells Hibernate to treat this as a plain varchar(20) instead of generating
    // a CHECK constraint. Prevents stale constraints when enum values change.
    @Column(columnDefinition = "varchar(20)")
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private ExchangeStatus status = ExchangeStatus.PENDING;

    private String message;

    private Long skillId;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    public enum ExchangeStatus {
        PENDING, ACCEPTED, REJECTED, ENDED
    }

}
