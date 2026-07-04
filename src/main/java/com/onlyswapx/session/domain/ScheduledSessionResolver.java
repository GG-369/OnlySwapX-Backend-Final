package com.onlyswapx.session.domain;

import com.onlyswapx.credit.domain.CreditService;
import com.onlyswapx.session.infrastructure.SessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ScheduledSessionResolver {
    private final SessionRepository sessionRepository;
    private final CreditService creditService;

    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void resolveExpiredSessions() {
        LocalDateTime now = LocalDateTime.now();

        List<Session> expiredProposals = sessionRepository
                .findExpiredProposals(now.minusHours(24));
        for (Session session : expiredProposals) {
            session.setStatus(Session.SessionStatus.CANCELLED);
            sessionRepository.save(session);
            log.info("Auto-cancelled expired proposal: session {}", session.getId());
        }

        List<Session> expiredScheduled = sessionRepository
                .findExpiredScheduled(now);
        for (Session session : expiredScheduled) {
            if (session.getTeacherConfirmed() && session.getStudentConfirmed()) {
                creditService.releaseEscrow(session);
                log.info("Auto-released escrow (both confirmed): session {}", session.getId());
            } else if (session.getTeacherConfirmed() || session.getStudentConfirmed()) {
                creditService.releaseEscrow(session);
                log.info("Auto-released escrow (one confirmed, silence=acceptance): session {}", session.getId());
            } else {
                creditService.refundEscrow(session.getId());
                session.setStatus(Session.SessionStatus.CANCELLED);
                sessionRepository.save(session);
                log.info("Auto-refunded escrow (nobody confirmed): session {}", session.getId());
            }
        }
    }
}
