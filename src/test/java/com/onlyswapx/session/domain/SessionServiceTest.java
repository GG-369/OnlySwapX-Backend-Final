package com.onlyswapx.session.domain;

import com.onlyswapx.credit.domain.CreditService;
import com.onlyswapx.exceptions.InvalidOperationException;
import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.review.infrastructure.ReviewRepository;
import com.onlyswapx.session.dto.SessionCreateRequest;
import com.onlyswapx.session.dto.SessionDetailResponse;
import com.onlyswapx.session.dto.SessionSummaryResponse;
import com.onlyswapx.skill.domain.Skill;
import com.onlyswapx.skill.infrastructure.SkillRepository;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest {

    @Mock SessionRepository sessionRepository;
    @Mock ExchangeRepository exchangeRepository;
    @Mock UserRepository userRepository;
    @Mock SkillRepository skillRepository;
    @Mock ReviewRepository reviewRepository;
    @Mock CreditService creditService;

    @InjectMocks SessionService sessionService;

    private User teacher;
    private User student;
    private ExchangeRequest exchange;
    private SessionCreateRequest request;

    @BeforeEach
    void setUp() {
        teacher = User.builder().id(1L).email("teacher@test.com").fullName("Teacher").build();
        student = User.builder().id(2L).email("student@test.com").fullName("Student").build();
        exchange = ExchangeRequest.builder().id(10L).requester(student).receiver(teacher)
                .skillId(100L).status(ExchangeRequest.ExchangeStatus.ACCEPTED).build();
        request = new SessionCreateRequest();
        request.setExchangeId(10L);
        request.setTeacherId(1L);
        request.setStudentId(2L);
        request.setTopic("Java");
        request.setScheduledAt(LocalDateTime.now().plusDays(1));
        request.setCreditsAmount(5);
        request.setDurationMinutes(60);
    }

    @Test
    @DisplayName("Should create session when exchange is accepted")
    void shouldCreateSessionWhenExchangeIsAccepted() {
        Skill skill = Skill.builder().id(100L).user(teacher).skillType(Skill.SkillType.OFFER).name("Java").build();
        when(userRepository.findByEmail("student@test.com")).thenReturn(Optional.of(student));
        when(exchangeRepository.findById(10L)).thenReturn(Optional.of(exchange));
        when(skillRepository.findById(100L)).thenReturn(Optional.of(skill));
        when(sessionRepository.countByExchangeIdAndCreatedAtAfter(eq(10L), any())).thenReturn(0L);
        when(sessionRepository.save(any())).thenAnswer(i -> {
            Session s = i.getArgument(0);
            s.setId(100L);
            return s;
        });

        SessionDetailResponse response = sessionService.create(request, "student@test.com");

        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getTopic()).isEqualTo("Java");
    }

    @Test
    @DisplayName("Should throw InvalidOperation when exchange is not accepted")
    void shouldThrowInvalidOperationWhenExchangeIsNotAccepted() {
        exchange.setStatus(ExchangeRequest.ExchangeStatus.PENDING);
        when(userRepository.findByEmail("student@test.com")).thenReturn(Optional.of(student));
        when(exchangeRepository.findById(10L)).thenReturn(Optional.of(exchange));

        assertThatThrownBy(() -> sessionService.create(request, "student@test.com"))
                .isInstanceOf(InvalidOperationException.class);
        verify(creditService, never()).holdEscrow(any());
    }

    @Test
    @DisplayName("Should throw ResourceNotFound when exchange does not exist")
    void shouldThrowResourceNotFoundWhenExchangeDoesNotExist() {
        when(userRepository.findByEmail("student@test.com")).thenReturn(Optional.of(student));
        when(exchangeRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sessionService.create(request, "student@test.com"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should cancel session and refund escrow when called")
    void shouldCancelSessionAndRefundEscrowWhenCalled() {
        Session session = Session.builder().id(100L).exchange(exchange)
                .teacher(teacher).student(student).topic("Java")
                .scheduledAt(LocalDateTime.now().plusDays(1)).creditsAmount(5)
                .status(Session.SessionStatus.SCHEDULED).build();
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));

        SessionDetailResponse response = sessionService.cancel(100L, "student@test.com");

        assertThat(response.getStatus()).isEqualTo(Session.SessionStatus.CANCELLED);
        verify(creditService).refundEscrow(100L);
    }

    @Test
    @DisplayName("Should return user sessions when teacher or student")
    void shouldReturnUserSessionsWhenTeacherOrStudent() {
        Session asTeacher = Session.builder().id(1L).exchange(exchange)
                .teacher(teacher).student(student).createdBy(teacher).topic("A")
                .scheduledAt(LocalDateTime.now().plusDays(1)).creditsAmount(5).build();
        Skill skill = Skill.builder().id(100L).name("Java").build();
        when(userRepository.findByEmail("teacher@test.com")).thenReturn(Optional.of(teacher));
        when(sessionRepository.findByTeacherId(1L)).thenReturn(new java.util.ArrayList<>(List.of(asTeacher)));
        when(sessionRepository.findByStudentId(1L)).thenReturn(new java.util.ArrayList<>());
        when(skillRepository.findById(100L)).thenReturn(Optional.of(skill));
        when(reviewRepository.existsBySessionIdAndReviewerId(1L, 1L)).thenReturn(false);

        List<SessionSummaryResponse> result = sessionService.getMySessions("teacher@test.com");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSkillName()).isEqualTo("Java");
        assertThat(result.get(0).getHasReviewedByCurrentUser()).isFalse();
    }
}
