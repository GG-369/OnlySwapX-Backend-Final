package com.onlyswapx.session.infrastructure;

import com.onlyswapx.AbstractRepositoryTest;
import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.session.domain.Session;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SessionRepositoryTest extends AbstractRepositoryTest {

    @Autowired SessionRepository sessionRepository;
    @Autowired ExchangeRepository exchangeRepository;
    @Autowired UserRepository userRepository;

    private User teacher;
    private User student;
    private ExchangeRequest exchange;

    @BeforeEach
    void setUp() {
        sessionRepository.deleteAll();
        exchangeRepository.deleteAll();
        userRepository.deleteAll();
        teacher = userRepository.save(User.builder()
                .email("teacher@test.com").password("hash").fullName("Teacher").build());
        student = userRepository.save(User.builder()
                .email("student@test.com").password("hash").fullName("Student").build());
        exchange = exchangeRepository.save(ExchangeRequest.builder()
                .requester(student).receiver(teacher).message("").build());
    }

    private Session buildSession() {
        return Session.builder().exchange(exchange).teacher(teacher).student(student).createdBy(teacher)
                .topic("Java").scheduledAt(LocalDateTime.now().plusDays(1))
                .creditsAmount(5).status(Session.SessionStatus.PROPOSED).build();
    }

    @Test
    @DisplayName("Should return sessions when teacher has sessions")
    void shouldReturnSessionsWhenTeacherHasSessions() {
        sessionRepository.save(buildSession());

        List<Session> result = sessionRepository.findByTeacherId(teacher.getId());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTopic()).isEqualTo("Java");
    }

    @Test
    @DisplayName("Should return sessions when student has sessions")
    void shouldReturnSessionsWhenStudentHasSessions() {
        sessionRepository.save(buildSession());

        List<Session> result = sessionRepository.findByStudentId(student.getId());

        assertThat(result).hasSize(1);
    }

    @Test
    @DisplayName("Should return empty when teacher has no sessions")
    void shouldReturnEmptyWhenTeacherHasNoSessions() {
        List<Session> result = sessionRepository.findByTeacherId(student.getId());
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should persist default scheduled status when session created")
    void shouldPersistDefaultScheduledStatusWhenSessionCreated() {
        Session saved = sessionRepository.save(buildSession());
        assertThat(saved.getStatus()).isEqualTo(Session.SessionStatus.PROPOSED);
        assertThat(saved.getTeacherConfirmed()).isFalse();
        assertThat(saved.getStudentConfirmed()).isFalse();
    }
}
