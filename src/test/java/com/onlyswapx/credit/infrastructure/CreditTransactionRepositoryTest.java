package com.onlyswapx.credit.infrastructure;

import com.onlyswapx.AbstractRepositoryTest;
import com.onlyswapx.credit.domain.CreditTransaction;
import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.session.domain.Session;
import com.onlyswapx.session.infrastructure.SessionRepository;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CreditTransactionRepositoryTest extends AbstractRepositoryTest {

    @Autowired CreditTransactionRepository transactionRepository;
    @Autowired SessionRepository sessionRepository;
    @Autowired ExchangeRepository exchangeRepository;
    @Autowired UserRepository userRepository;

    private User teacher;
    private User student;
    private Session session;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        sessionRepository.deleteAll();
        exchangeRepository.deleteAll();
        userRepository.deleteAll();

        teacher = userRepository.save(User.builder()
                .email("teacher@test.com").password("hash").fullName("Teacher").build());
        student = userRepository.save(User.builder()
                .email("student@test.com").password("hash").fullName("Student").build());
        ExchangeRequest exchange = exchangeRepository.save(ExchangeRequest.builder()
                .requester(student).receiver(teacher).message("").build());
        session = sessionRepository.save(Session.builder()
                .exchange(exchange).teacher(teacher).student(student).createdBy(teacher).topic("Java")
                .scheduledAt(LocalDateTime.now().plusDays(1)).creditsAmount(5).build());
    }

    private CreditTransaction buildTx(CreditTransaction.TransactionType type) {
        return CreditTransaction.builder()
                .fromUser(student).toUser(teacher).session(session)
                .amount(5).transactionType(type).description("test").build();
    }

    @Test
    @DisplayName("Should return transactions when session has transactions")
    void shouldReturnTransactionsWhenSessionHasTransactions() {
        transactionRepository.save(buildTx(CreditTransaction.TransactionType.ESCROW_HOLD));
        transactionRepository.save(buildTx(CreditTransaction.TransactionType.ESCROW_RELEASE));

        List<CreditTransaction> result = transactionRepository.findBySessionId(session.getId());

        assertThat(result).hasSize(2);
    }

    @Test
    @DisplayName("Should return empty when session has no transactions")
    void shouldReturnEmptyWhenSessionHasNoTransactions() {
        List<CreditTransaction> result = transactionRepository.findBySessionId(session.getId());
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should persist transaction type when transaction saved")
    void shouldPersistTransactionTypeWhenTransactionSaved() {
        CreditTransaction saved = transactionRepository.save(
                buildTx(CreditTransaction.TransactionType.ESCROW_HOLD));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getTransactionType()).isEqualTo(CreditTransaction.TransactionType.ESCROW_HOLD);
        assertThat(saved.getAmount()).isEqualTo(5);
    }
}
