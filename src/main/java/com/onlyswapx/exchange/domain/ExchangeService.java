package com.onlyswapx.exchange.domain;

import com.onlyswapx.exceptions.BusinessValidationException;
import com.onlyswapx.exceptions.ForbiddenOperationException;
import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.exchange.dto.ExchangeCreateRequest;
import com.onlyswapx.exchange.dto.ExchangeDetailResponse;
import com.onlyswapx.exchange.dto.ExchangeSummaryResponse;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.skill.infrastructure.SkillRepository;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExchangeService {
    private final ExchangeRepository exchangeRepository;
    private final UserRepository userRepository;
    private final SkillRepository skillRepository;
    private final ApplicationEventPublisher eventPublisher;

    private static final int DAILY_EXCHANGE_LIMIT = 10;
    private static final int REJECTION_COOLDOWN_HOURS = 24;

    @Transactional
    public ExchangeDetailResponse create(String requesterEmail, ExchangeCreateRequest request) {
        User requester = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Requester not found"));
        User receiver = userRepository.findById(request.getReceiverId())
                .orElseThrow(() -> new ResourceNotFoundException("Receiver not found"));

        if (requester.getId().equals(receiver.getId())) {
            throw new BusinessValidationException("Cannot create an exchange with yourself");
        }

        skillRepository.findById(request.getSkillId())
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found"));

        ExchangeRequest lastRejected = exchangeRepository
                .findTopByRequesterIdAndReceiverIdAndSkillIdOrderByCreatedAtDesc(
                        requester.getId(), receiver.getId(), request.getSkillId());
        if (lastRejected != null
                && lastRejected.getStatus() == ExchangeRequest.ExchangeStatus.REJECTED
                && lastRejected.getCreatedAt().isAfter(LocalDateTime.now().minusHours(REJECTION_COOLDOWN_HOURS))) {
            throw new BusinessValidationException(
                    "This proposal was recently rejected. Please try again later.");
        }

        boolean hasActive = exchangeRepository.existsByRequesterIdAndReceiverIdAndSkillIdAndStatusIn(
                requester.getId(), receiver.getId(), request.getSkillId(),
                List.of(ExchangeRequest.ExchangeStatus.PENDING, ExchangeRequest.ExchangeStatus.ACCEPTED));
        if (hasActive) {
            throw new BusinessValidationException(
                    "An active exchange for this skill already exists between you and this user.");
        }

        long todayCount = exchangeRepository.countByRequesterIdAndCreatedAtAfter(
                requester.getId(), LocalDateTime.now().toLocalDate().atStartOfDay());
        if (todayCount >= DAILY_EXCHANGE_LIMIT) {
            throw new BusinessValidationException(
                    "You have reached the daily limit of " + DAILY_EXCHANGE_LIMIT + " exchange proposals.");
        }

        ExchangeRequest exchange = ExchangeRequest.builder()
                .requester(requester)
                .receiver(receiver)
                .skillId(request.getSkillId())
                .message(request.getMessage())
                .build();

        return ExchangeMapper.toDetailResponse(exchangeRepository.save(exchange));
    }

    @Transactional
    public ExchangeDetailResponse accept(Long exchangeId, String userEmail) {
        ExchangeRequest exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new ResourceNotFoundException("Exchange not found"));
        if (!exchange.getReceiver().getEmail().equals(userEmail)) {
            throw new ForbiddenOperationException("Not authorized");
        }
        exchange.setStatus(ExchangeRequest.ExchangeStatus.ACCEPTED);
        ExchangeRequest saved = exchangeRepository.save(exchange);
        eventPublisher.publishEvent(new ExchangeAcceptedEvent(this, saved));
        return ExchangeMapper.toDetailResponse(saved);
    }

    @Transactional
    public ExchangeDetailResponse reject(Long exchangeId, String userEmail) {
        ExchangeRequest exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new ResourceNotFoundException("Exchange not found"));
        if (!exchange.getReceiver().getEmail().equals(userEmail)) {
            throw new ForbiddenOperationException("Not authorized");
        }
        exchange.setStatus(ExchangeRequest.ExchangeStatus.REJECTED);
        return ExchangeMapper.toDetailResponse(exchangeRepository.save(exchange));
    }

    @Transactional
    public ExchangeDetailResponse end(Long exchangeId, String userEmail) {
        ExchangeRequest exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new ResourceNotFoundException("Exchange not found"));
        boolean isRequester = exchange.getRequester().getEmail().equals(userEmail);
        boolean isReceiver = exchange.getReceiver().getEmail().equals(userEmail);
        if (!isRequester && !isReceiver) {
            throw new ForbiddenOperationException("Not authorized");
        }
        if (exchange.getStatus() != ExchangeRequest.ExchangeStatus.ACCEPTED) {
            throw new BusinessValidationException("Can only end an accepted exchange");
        }
        exchange.setStatus(ExchangeRequest.ExchangeStatus.ENDED);
        return ExchangeMapper.toDetailResponse(exchangeRepository.save(exchange));
    }

    @Transactional(readOnly = true)
    public Page<ExchangeSummaryResponse> getMyExchanges(String userEmail, Pageable pageable) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Page<ExchangeRequest> page = exchangeRepository.findByRequesterIdOrReceiverId(
                user.getId(), user.getId(), pageable);
        return page.map(exchange -> {
            String skillName = exchange.getSkillId() != null
                    ? skillRepository.findById(exchange.getSkillId())
                            .map(skill -> skill.getName())
                            .orElse(null)
                    : null;
            return ExchangeMapper.toSummaryResponse(exchange, skillName);
        });
    }

    @Transactional(readOnly = true)
    public ExchangeDetailResponse getById(Long exchangeId, String userEmail) {
        ExchangeRequest exchange = exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new ResourceNotFoundException("Exchange not found"));
        boolean isRequester = exchange.getRequester().getEmail().equals(userEmail);
        boolean isReceiver = exchange.getReceiver().getEmail().equals(userEmail);
        if (!isRequester && !isReceiver) {
            throw new ForbiddenOperationException("Not authorized to view this exchange");
        }
        String skillName = exchange.getSkillId() != null
                ? skillRepository.findById(exchange.getSkillId())
                        .map(skill -> skill.getName())
                        .orElse(null)
                : null;
        return ExchangeMapper.toDetailResponse(exchange, skillName);
    }

    @Transactional(readOnly = true)
    public java.util.Map<String, Object> checkExisting(String userEmail, Long receiverId, Long skillId) {
        User requester = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (requester.getId().equals(receiverId)) {
            return java.util.Map.of("exists", true, "reason", "self");
        }

        ExchangeRequest active = null;
        var statuses = List.of(ExchangeRequest.ExchangeStatus.PENDING, ExchangeRequest.ExchangeStatus.ACCEPTED);
        if (exchangeRepository.existsByRequesterIdAndReceiverIdAndSkillIdAndStatusIn(
                requester.getId(), receiverId, skillId, statuses)) {
            active = exchangeRepository.findTopByRequesterIdAndReceiverIdAndSkillIdOrderByCreatedAtDesc(
                    requester.getId(), receiverId, skillId);
        }

        if (active != null) {
            return java.util.Map.of(
                    "exists", true,
                    "reason", "active",
                    "status", active.getStatus().name());
        }

        ExchangeRequest lastRejected = exchangeRepository
                .findTopByRequesterIdAndReceiverIdAndSkillIdOrderByCreatedAtDesc(
                        requester.getId(), receiverId, skillId);

        if (lastRejected != null
                && lastRejected.getStatus() == ExchangeRequest.ExchangeStatus.REJECTED
                && lastRejected.getCreatedAt().isAfter(LocalDateTime.now().minusHours(REJECTION_COOLDOWN_HOURS))) {
            return java.util.Map.of("exists", true, "reason", "cooldown");
        }

        return java.util.Map.of("exists", false);
    }
}
