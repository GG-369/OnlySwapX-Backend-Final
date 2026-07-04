package com.onlyswapx.exchange.domain;

import com.onlyswapx.exceptions.BusinessValidationException;
import com.onlyswapx.exceptions.ForbiddenOperationException;
import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.exchange.dto.ExchangeCreateRequest;
import com.onlyswapx.exchange.dto.ExchangeDetailResponse;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.skill.domain.Skill;
import com.onlyswapx.skill.infrastructure.SkillRepository;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExchangeServiceTest {

    @Mock ExchangeRepository exchangeRepository;
    @Mock UserRepository userRepository;
    @Mock SkillRepository skillRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks ExchangeService exchangeService;

    private User buildUser(Long id, String email) {
        return User.builder().id(id).email(email)
                .password("hash").fullName("User " + id).build();
    }

    private ExchangeRequest buildExchange(User requester, User receiver) {
        return ExchangeRequest.builder()
                .id(1L).requester(requester).receiver(receiver)
                .message("Hello").status(ExchangeRequest.ExchangeStatus.PENDING).build();
    }

    private Skill buildSkill(Long id) {
        return Skill.builder().id(id).name("JavaScript").skillType(Skill.SkillType.OFFER).build();
    }

    private void mockCreatePrerequisites(User requester, User receiver, Long skillId) {
        when(userRepository.findByEmail("r@test.com")).thenReturn(Optional.of(requester));
        when(userRepository.findById(2L)).thenReturn(Optional.of(receiver));
        when(skillRepository.findById(skillId)).thenReturn(Optional.of(buildSkill(skillId)));
        when(exchangeRepository.findTopByRequesterIdAndReceiverIdAndSkillIdOrderByCreatedAtDesc(
                requester.getId(), receiver.getId(), skillId)).thenReturn(null);
        when(exchangeRepository.existsByRequesterIdAndReceiverIdAndSkillIdAndStatusIn(
                requester.getId(), receiver.getId(), skillId,
                List.of(ExchangeRequest.ExchangeStatus.PENDING, ExchangeRequest.ExchangeStatus.ACCEPTED)))
                .thenReturn(false);
        when(exchangeRepository.countByRequesterIdAndCreatedAtAfter(any(), any())).thenReturn(0L);
    }

    @Test
    @DisplayName("Should return exchange response when created successfully")
    void shouldReturnExchangeResponseWhenCreatedSuccessfully() {
        User requester = buildUser(1L, "r@test.com");
        User receiver = buildUser(2L, "v@test.com");
        ExchangeRequest saved = buildExchange(requester, receiver);

        mockCreatePrerequisites(requester, receiver, 99L);
        when(exchangeRepository.save(any())).thenReturn(saved);

        ExchangeCreateRequest req = new ExchangeCreateRequest();
        req.setReceiverId(2L);
        req.setSkillId(99L);
        req.setMessage("Hello");

        ExchangeDetailResponse resp = exchangeService.create("r@test.com", req);

        assertThat(resp.getStatus()).isEqualTo(ExchangeRequest.ExchangeStatus.PENDING);
        assertThat(resp.getRequesterId()).isEqualTo(1L);
        assertThat(resp.getReceiverId()).isEqualTo(2L);
    }

    @Test
    @DisplayName("Should throw BusinessValidationException when creating exchange with self")
    void shouldThrowBusinessValidationWhenCreatingExchangeWithSelf() {
        User user = buildUser(1L, "u@test.com");
        when(userRepository.findByEmail("u@test.com")).thenReturn(Optional.of(user));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        ExchangeCreateRequest req = new ExchangeCreateRequest();
        req.setReceiverId(1L);
        req.setSkillId(99L);
        req.setMessage("");

        assertThatThrownBy(() -> exchangeService.create("u@test.com", req))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("yourself");

        verify(exchangeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when receiver does not exist")
    void shouldThrowResourceNotFoundWhenReceiverDoesNotExist() {
        User requester = buildUser(1L, "r@test.com");
        when(userRepository.findByEmail("r@test.com")).thenReturn(Optional.of(requester));
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        ExchangeCreateRequest req = new ExchangeCreateRequest();
        req.setReceiverId(99L);
        req.setSkillId(1L);

        assertThatThrownBy(() -> exchangeService.create("r@test.com", req))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should throw when active exchange already exists for same skill")
    void shouldThrowWhenActiveExchangeExistsForSameSkill() {
        User requester = buildUser(1L, "r@test.com");
        User receiver = buildUser(2L, "v@test.com");

        when(userRepository.findByEmail("r@test.com")).thenReturn(Optional.of(requester));
        when(userRepository.findById(2L)).thenReturn(Optional.of(receiver));
        when(skillRepository.findById(99L)).thenReturn(Optional.of(buildSkill(99L)));
        when(exchangeRepository.findTopByRequesterIdAndReceiverIdAndSkillIdOrderByCreatedAtDesc(
                1L, 2L, 99L)).thenReturn(null);
        when(exchangeRepository.existsByRequesterIdAndReceiverIdAndSkillIdAndStatusIn(
                1L, 2L, 99L,
                List.of(ExchangeRequest.ExchangeStatus.PENDING, ExchangeRequest.ExchangeStatus.ACCEPTED)))
                .thenReturn(true);

        ExchangeCreateRequest req = new ExchangeCreateRequest();
        req.setReceiverId(2L);
        req.setSkillId(99L);

        assertThatThrownBy(() -> exchangeService.create("r@test.com", req))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("active exchange");
    }

    @Test
    @DisplayName("Should throw when daily rate limit exceeded")
    void shouldThrowWhenDailyRateLimitExceeded() {
        User requester = buildUser(1L, "r@test.com");
        User receiver = buildUser(2L, "v@test.com");

        when(userRepository.findByEmail("r@test.com")).thenReturn(Optional.of(requester));
        when(userRepository.findById(2L)).thenReturn(Optional.of(receiver));
        when(skillRepository.findById(99L)).thenReturn(Optional.of(buildSkill(99L)));
        when(exchangeRepository.findTopByRequesterIdAndReceiverIdAndSkillIdOrderByCreatedAtDesc(
                1L, 2L, 99L)).thenReturn(null);
        when(exchangeRepository.existsByRequesterIdAndReceiverIdAndSkillIdAndStatusIn(
                1L, 2L, 99L,
                List.of(ExchangeRequest.ExchangeStatus.PENDING, ExchangeRequest.ExchangeStatus.ACCEPTED)))
                .thenReturn(false);
        when(exchangeRepository.countByRequesterIdAndCreatedAtAfter(any(), any())).thenReturn(10L);

        ExchangeCreateRequest req = new ExchangeCreateRequest();
        req.setReceiverId(2L);
        req.setSkillId(99L);

        assertThatThrownBy(() -> exchangeService.create("r@test.com", req))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("daily limit");
    }

    @Test
    @DisplayName("Should throw when re-proposing within 24h of rejection")
    void shouldThrowWhenReproposingWithin24hOfRejection() {
        User requester = buildUser(1L, "r@test.com");
        User receiver = buildUser(2L, "v@test.com");
        ExchangeRequest rejected = ExchangeRequest.builder()
                .id(5L).requester(requester).receiver(receiver)
                .skillId(99L).status(ExchangeRequest.ExchangeStatus.REJECTED)
                .createdAt(LocalDateTime.now().minusHours(2))
                .build();

        when(userRepository.findByEmail("r@test.com")).thenReturn(Optional.of(requester));
        when(userRepository.findById(2L)).thenReturn(Optional.of(receiver));
        when(skillRepository.findById(99L)).thenReturn(Optional.of(buildSkill(99L)));
        when(exchangeRepository.findTopByRequesterIdAndReceiverIdAndSkillIdOrderByCreatedAtDesc(
                1L, 2L, 99L)).thenReturn(rejected);

        ExchangeCreateRequest req = new ExchangeCreateRequest();
        req.setReceiverId(2L);
        req.setSkillId(99L);

        assertThatThrownBy(() -> exchangeService.create("r@test.com", req))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("recently rejected");
    }

    @Test
    @DisplayName("Should return accepted exchange when receiver accepts")
    void shouldReturnAcceptedExchangeWhenReceiverAccepts() {
        User requester = buildUser(1L, "r@test.com");
        User receiver = buildUser(2L, "v@test.com");
        ExchangeRequest exchange = buildExchange(requester, receiver);

        when(exchangeRepository.findById(1L)).thenReturn(Optional.of(exchange));
        when(exchangeRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        ExchangeDetailResponse resp = exchangeService.accept(1L, "v@test.com");

        assertThat(resp.getStatus()).isEqualTo(ExchangeRequest.ExchangeStatus.ACCEPTED);
    }

    @Test
    @DisplayName("Should throw ForbiddenOperationException when non receiver tries to accept")
    void shouldThrowForbiddenWhenNonReceiverTriesToAccept() {
        User requester = buildUser(1L, "r@test.com");
        User receiver = buildUser(2L, "v@test.com");
        ExchangeRequest exchange = buildExchange(requester, receiver);

        when(exchangeRepository.findById(1L)).thenReturn(Optional.of(exchange));

        assertThatThrownBy(() -> exchangeService.accept(1L, "r@test.com"))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    @DisplayName("Should end accepted exchange when either party requests")
    void shouldEndAcceptedExchangeWhenEitherPartyRequests() {
        User requester = buildUser(1L, "r@test.com");
        User receiver = buildUser(2L, "v@test.com");
        ExchangeRequest exchange = ExchangeRequest.builder()
                .id(1L).requester(requester).receiver(receiver)
                .status(ExchangeRequest.ExchangeStatus.ACCEPTED).build();

        when(exchangeRepository.findById(1L)).thenReturn(Optional.of(exchange));
        when(exchangeRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        ExchangeDetailResponse resp = exchangeService.end(1L, "r@test.com");

        assertThat(resp.getStatus()).isEqualTo(ExchangeRequest.ExchangeStatus.ENDED);
    }

    @Test
    @DisplayName("Should throw when trying to end non-accepted exchange")
    void shouldThrowWhenTryingToEndNonAcceptedExchange() {
        User requester = buildUser(1L, "r@test.com");
        User receiver = buildUser(2L, "v@test.com");
        ExchangeRequest exchange = buildExchange(requester, receiver);

        when(exchangeRepository.findById(1L)).thenReturn(Optional.of(exchange));

        assertThatThrownBy(() -> exchangeService.end(1L, "r@test.com"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Can only end an accepted exchange");
    }

    @Test
    @DisplayName("Should throw when non participant tries to end exchange")
    void shouldThrowWhenNonParticipantTriesToEndExchange() {
        User requester = buildUser(1L, "r@test.com");
        User receiver = buildUser(2L, "v@test.com");
        User outsider = buildUser(3L, "x@test.com");
        ExchangeRequest exchange = ExchangeRequest.builder()
                .id(1L).requester(requester).receiver(receiver)
                .status(ExchangeRequest.ExchangeStatus.ACCEPTED).build();

        when(exchangeRepository.findById(1L)).thenReturn(Optional.of(exchange));

        assertThatThrownBy(() -> exchangeService.end(1L, "x@test.com"))
                .isInstanceOf(ForbiddenOperationException.class);
    }
}
