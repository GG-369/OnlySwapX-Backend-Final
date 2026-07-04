package com.onlyswapx.message.domain;

import com.onlyswapx.email.EmailService;
import com.onlyswapx.exchange.domain.ExchangeAcceptedEvent;
import com.onlyswapx.session.domain.SessionCompletedEvent;
import com.onlyswapx.user.domain.UserRegisteredEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Slf4j
@RequiredArgsConstructor
public class NotificationEventListener {
    private final EmailService emailService;

    @Async("taskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSessionCompleted(SessionCompletedEvent event) {
        var session = event.getSession();
        log.info("[ASYNC EVENT] Session '{}' completed. Teacher: {} received {} credits.",
                session.getTopic(),
                session.getTeacher().getFullName(),
                session.getCreditsAmount());
        emailService.sendSessionCompletedEmail(
                session.getTeacher().getEmail(),
                session.getTeacher().getFullName(),
                session.getTopic(),
                session.getCreditsAmount()
        );
    }

    @Async("taskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserRegistered(UserRegisteredEvent event) {
        var user = event.getUser();
        log.info("[EVENT] New user registered: {}", user.getEmail());
        emailService.sendVerificationCodeEmail(user.getEmail(), user.getFullName(), user.getVerificationCode());
    }

    @Async("taskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onExchangeAccepted(ExchangeAcceptedEvent event) {
        var exchange = event.getExchange();
        log.info("[ASYNC EVENT] Exchange {} accepted by {}", exchange.getId(),
                exchange.getReceiver().getEmail());
        emailService.sendExchangeAcceptedEmail(
                exchange.getRequester().getEmail(),
                exchange.getRequester().getFullName(),
                exchange.getReceiver().getFullName()
        );
    }
}