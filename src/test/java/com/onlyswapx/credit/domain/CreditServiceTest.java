package com.onlyswapx.credit.domain;

import com.onlyswapx.credit.infrastructure.CreditTransactionRepository;
import com.onlyswapx.exceptions.InsufficientCreditsException;
import com.onlyswapx.session.domain.Session;
import com.onlyswapx.session.infrastructure.SessionRepository;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CreditServiceTest {
    @Mock UserRepository userRepository;
    @Mock
    SessionRepository sessionRepository;
    @Mock CreditTransactionRepository transactionRepository;
    @Mock ApplicationEventPublisher eventPublisher;

    @InjectMocks CreditService creditService;

    private User teacher;
    private User student;
    private Session session;

    @BeforeEach
    void setUp() {
        teacher = User.builder()
                .id(1L).email("teacher@uni.edu.pe")
                .password("hash").fullName("Teacher")
                .creditsBalance(5).role("USER").build();

        student = User.builder()
                .id(2L).email("student@uni.edu.pe")
                .password("hash").fullName("Student")
                .creditsBalance(20).role("USER").build();

        session = Session.builder()
                .id(1L).teacher(teacher).student(student)
                .topic("Java").creditsAmount(5)
                .status(Session.SessionStatus.SCHEDULED)
                .teacherConfirmed(false).studentConfirmed(false)
                .build();
    }

    @Test
    @DisplayName("Should deduct credits from student when escrow held")
    void shouldDeductCreditsFromStudentWhenEscrowHeld() {
        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));

        creditService.holdEscrow(1L);

        assertThat(student.getCreditsBalance()).isEqualTo(15);
        verify(userRepository).save(student);
        verify(transactionRepository).save(any(CreditTransaction.class));
    }

    @Test
    @DisplayName("Should throw InsufficientCreditsException when balance too low")
    void shouldThrowInsufficientCreditsWhenBalanceTooLow() {
        student.setCreditsBalance(3);
        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> creditService.holdEscrow(1L))
                .isInstanceOf(InsufficientCreditsException.class)
                .hasMessageContaining("Insufficient");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should release credits to teacher when both confirm")
    void shouldReleaseCreditsToTeacherWhenBothConfirm() {
        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));
        when(userRepository.findByEmail("teacher@uni.edu.pe")).thenReturn(Optional.of(teacher));
        when(userRepository.findByEmail("student@uni.edu.pe")).thenReturn(Optional.of(student));

        creditService.confirmSession(1L, "teacher@uni.edu.pe");
        creditService.confirmSession(1L, "student@uni.edu.pe");

        assertThat(session.getStatus()).isEqualTo(Session.SessionStatus.COMPLETED);
        assertThat(teacher.getCreditsBalance()).isEqualTo(10);
        verify(eventPublisher).publishEvent(any());
    }

    @Test
    @DisplayName("Should refund student when session cancelled")
    void shouldRefundStudentWhenSessionCancelled() {
        CreditTransaction hold = CreditTransaction.builder()
                .id(1L).fromUser(student).session(session)
                .amount(5).transactionType(CreditTransaction.TransactionType.ESCROW_HOLD)
                .build();

        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));
        when(transactionRepository.findBySessionId(1L)).thenReturn(java.util.List.of(hold));

        creditService.refundEscrow(1L);

        assertThat(student.getCreditsBalance()).isEqualTo(25);
        verify(userRepository).save(student);
    }
}
