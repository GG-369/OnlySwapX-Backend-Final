package com.onlyswapx.session.domain;

import com.onlyswapx.credit.domain.CreditService;
import com.onlyswapx.exceptions.BusinessValidationException;
import com.onlyswapx.exceptions.InvalidOperationException;
import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.session.dto.SessionCreateRequest;
import com.onlyswapx.session.dto.SessionDetailResponse;
import com.onlyswapx.session.dto.SessionSummaryResponse;
import com.onlyswapx.session.dto.SessionUpdateRequest;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.review.infrastructure.ReviewRepository;
import com.onlyswapx.session.infrastructure.SessionRepository;
import com.onlyswapx.skill.domain.Skill;
import com.onlyswapx.skill.infrastructure.SkillRepository;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SessionService {
    private final SessionRepository sessionRepository;
    private final ExchangeRepository exchangeRepository;
    private final UserRepository userRepository;
    private final SkillRepository skillRepository;
    private final ReviewRepository reviewRepository;
    private final CreditService creditService;

    private static final int DAILY_SESSION_LIMIT_PER_EXCHANGE = 3;

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public SessionDetailResponse create(SessionCreateRequest request, String userEmail) {
        User currentUser = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        ExchangeRequest exchange = exchangeRepository.findById(request.getExchangeId())
                .orElseThrow(() -> new ResourceNotFoundException("Exchange not found"));
        if (exchange.getStatus() != ExchangeRequest.ExchangeStatus.ACCEPTED) {
            throw new InvalidOperationException("Exchange must be ACCEPTED");
        }

        if (exchange.getSkillId() == null) {
            throw new InvalidOperationException("Exchange must reference a skill");
        }

        Skill skill = skillRepository.findById(exchange.getSkillId())
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found"));

        if (skill.getSkillType() != Skill.SkillType.OFFER && skill.getSkillType() != Skill.SkillType.WANT) {
            throw new InvalidOperationException("Exchange must reference a valid skill");
        }

        User teacher;
        User student;
        if (skill.getSkillType() == Skill.SkillType.OFFER) {
            teacher = skill.getUser();
            student = exchange.getRequester().getId().equals(teacher.getId())
                    ? exchange.getReceiver() : exchange.getRequester();
        } else {
            student = skill.getUser();
            teacher = exchange.getRequester().getId().equals(student.getId())
                    ? exchange.getReceiver() : exchange.getRequester();
        }

        long todayCount = sessionRepository.countByExchangeIdAndCreatedAtAfter(
                request.getExchangeId(), LocalDateTime.now().toLocalDate().atStartOfDay());
        if (todayCount >= DAILY_SESSION_LIMIT_PER_EXCHANGE) {
            throw new BusinessValidationException(
                    "You have reached the daily limit of " + DAILY_SESSION_LIMIT_PER_EXCHANGE
                            + " session proposals for this exchange.");
        }

        Session session = SessionMapper.toEntity(request, exchange, teacher, student, currentUser);
        Session saved = sessionRepository.save(session);
        return SessionMapper.toDetailResponse(saved);
    }

    @Transactional(readOnly = true)
    public SessionDetailResponse findById(Long id) {
        Session session = sessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        return SessionMapper.toDetailResponse(session);
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public SessionDetailResponse acceptSession(Long sessionId, String userEmail) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        if (session.getStatus() != Session.SessionStatus.PROPOSED) {
            throw new InvalidOperationException("Session is not in PROPOSED state");
        }
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (session.getCreatedBy().getId().equals(user.getId())) {
            throw new InvalidOperationException("Cannot accept your own session proposal");
        }
        session.setStatus(Session.SessionStatus.SCHEDULED);
        Session saved = sessionRepository.save(session);
        creditService.holdEscrow(saved.getId());
        return SessionMapper.toDetailResponse(saved);
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public SessionDetailResponse rejectSession(Long sessionId, String userEmail) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        if (session.getStatus() != Session.SessionStatus.PROPOSED) {
            throw new InvalidOperationException("Session is not in PROPOSED state");
        }
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (session.getCreatedBy().getId().equals(user.getId())) {
            throw new InvalidOperationException("Cannot reject your own session proposal");
        }
        session.setStatus(Session.SessionStatus.CANCELLED);
        return SessionMapper.toDetailResponse(sessionRepository.save(session));
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public SessionDetailResponse update(Long sessionId, String userEmail, SessionUpdateRequest request) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));

        if (request.getTopic() != null) session.setTopic(request.getTopic());
        if (request.getScheduledAt() != null) session.setScheduledAt(request.getScheduledAt());
        if (request.getCreditsAmount() != null) session.setCreditsAmount(request.getCreditsAmount());
        if (request.getDurationMinutes() != null) session.setDurationMinutes(request.getDurationMinutes());

        return SessionMapper.toDetailResponse(sessionRepository.save(session));
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public SessionDetailResponse cancel(Long sessionId, String userEmail) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        boolean wasScheduled = session.getStatus() == Session.SessionStatus.SCHEDULED;
        session.setStatus(Session.SessionStatus.CANCELLED);
        sessionRepository.save(session);
        if (wasScheduled) {
            creditService.refundEscrow(sessionId);
        }
        return SessionMapper.toDetailResponse(session);
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<SessionSummaryResponse> getMySessions(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        List<Session> sessions = new ArrayList<>(sessionRepository.findByTeacherId(user.getId()));
        sessions.addAll(sessionRepository.findByStudentId(user.getId()));
        return sessions.stream().map(s -> {
            String skillName = null;
            if (s.getExchange() != null && s.getExchange().getSkillId() != null) {
                skillName = skillRepository.findById(s.getExchange().getSkillId())
                        .map(Skill::getName).orElse(null);
            }
            boolean hasReviewed = reviewRepository.existsBySessionIdAndReviewerId(s.getId(), user.getId());
            return SessionMapper.toSummaryResponse(s, user.getId(), skillName, hasReviewed);
        }).toList();
    }

    @Transactional(readOnly = true)
    public int calculateSuggestedCredits(Long skillId) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found"));
        if (skill.getCategory() == null) return 3;

        long demand = skillRepository.countWantsByCategory(skill.getCategory());
        long supply = skillRepository.countOffersByCategory(skill.getCategory());

        if (supply == 0) return 3;

        double ratio = (double) demand / supply;
        double multiplier = Math.max(0.8, Math.min(1.5, ratio));
        return (int) Math.round(3 * multiplier);
    }
}
