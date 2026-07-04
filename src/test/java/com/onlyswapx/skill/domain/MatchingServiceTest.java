package com.onlyswapx.skill.domain;

import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.skill.dto.MatchSuggestedResponse;
import com.onlyswapx.skill.infrastructure.SkillRepository;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchingServiceTest {

    @Mock SkillRepository skillRepository;
    @Mock UserRepository userRepository;
    @Mock ExchangeRepository exchangeRepository;
    @InjectMocks MatchingService matchingService;

    private User buildUser(Long id, String email) {
        return User.builder().id(id).email(email).fullName("User " + id).build();
    }

    private Skill buildSkill(Long id, User user, Skill.SkillType type, String name) {
        return Skill.builder().id(id).user(user).name(name).skillType(type)
                .embeddingJson("[0.1, 0.2, 0.3]").build();
    }

    @Test
    @DisplayName("Should return empty when user has no WANT skills")
    void shouldReturnEmptyWhenNoWantSkills() {
        User user = buildUser(1L, "bob@test.com");
        when(userRepository.findByEmail("bob@test.com")).thenReturn(Optional.of(user));
        when(skillRepository.findByUserIdAndSkillType(1L, Skill.SkillType.WANT)).thenReturn(List.of());
        when(skillRepository.findBySkillType(Skill.SkillType.OFFER)).thenReturn(List.of());

        List<MatchSuggestedResponse> result = matchingService.getSuggested("bob@test.com");

        assertThat(result).isEmpty();
        verify(exchangeRepository, never()).findActiveBySkillIds(any(), any(), any());
        verify(exchangeRepository, never()).findRejectedSkillIdsAfter(any(), any(), any());
    }

    @Test
    @DisplayName("Should exclude skills with active exchanges")
    void shouldExcludeSkillsWithActiveExchanges() {
        User bob = buildUser(1L, "bob@test.com");
        User alice = buildUser(2L, "alice@test.com");
        Skill bobWant = buildSkill(10L, bob, Skill.SkillType.WANT, "Learn Java");
        Skill aliceOffer = buildSkill(20L, alice, Skill.SkillType.OFFER, "Java Spring Boot");

        when(userRepository.findByEmail("bob@test.com")).thenReturn(Optional.of(bob));
        when(skillRepository.findByUserIdAndSkillType(1L, Skill.SkillType.WANT)).thenReturn(List.of(bobWant));
        when(skillRepository.findBySkillType(Skill.SkillType.OFFER)).thenReturn(List.of(aliceOffer));

        // findActiveBySkillIds returns skill 20 as having an active exchange
        when(exchangeRepository.findActiveBySkillIds(eq(1L), eq(List.of(20L)), any()))
                .thenReturn(List.<Object[]>of(new Object[]{20L, ExchangeRequest.ExchangeStatus.PENDING}));
        when(exchangeRepository.findRejectedSkillIdsAfter(eq(1L), eq(List.of(20L)), any()))
                .thenReturn(List.of());

        List<MatchSuggestedResponse> result = matchingService.getSuggested("bob@test.com");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should exclude skills rejected within 24h")
    void shouldExcludeSkillsRejectedWithin24h() {
        User bob = buildUser(1L, "bob@test.com");
        User alice = buildUser(2L, "alice@test.com");
        Skill bobWant = buildSkill(10L, bob, Skill.SkillType.WANT, "Learn Java");
        Skill aliceOffer = buildSkill(20L, alice, Skill.SkillType.OFFER, "Java Spring Boot");

        when(userRepository.findByEmail("bob@test.com")).thenReturn(Optional.of(bob));
        when(skillRepository.findByUserIdAndSkillType(1L, Skill.SkillType.WANT)).thenReturn(List.of(bobWant));
        when(skillRepository.findBySkillType(Skill.SkillType.OFFER)).thenReturn(List.of(aliceOffer));

        when(exchangeRepository.findActiveBySkillIds(eq(1L), eq(List.of(20L)), any()))
                .thenReturn(List.<Object[]>of());
        when(exchangeRepository.findRejectedSkillIdsAfter(eq(1L), eq(List.of(20L)), any()))
                .thenReturn(List.of(20L));

        List<MatchSuggestedResponse> result = matchingService.getSuggested("bob@test.com");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should return match when no active exchange or recent rejection")
    void shouldReturnMatchWhenNoBlockingCondition() {
        User bob = buildUser(1L, "bob@test.com");
        User alice = buildUser(2L, "alice@test.com");
        Skill bobWant = buildSkill(10L, bob, Skill.SkillType.WANT, "Learn Java");
        Skill aliceOffer = buildSkill(20L, alice, Skill.SkillType.OFFER, "Java Spring Boot");

        when(userRepository.findByEmail("bob@test.com")).thenReturn(Optional.of(bob));
        when(skillRepository.findByUserIdAndSkillType(1L, Skill.SkillType.WANT)).thenReturn(List.of(bobWant));
        when(skillRepository.findBySkillType(Skill.SkillType.OFFER)).thenReturn(List.of(aliceOffer));

        when(exchangeRepository.findActiveBySkillIds(eq(1L), eq(List.of(20L)), any()))
                .thenReturn(List.<Object[]>of());
        when(exchangeRepository.findRejectedSkillIdsAfter(eq(1L), eq(List.of(20L)), any()))
                .thenReturn(List.of());

        List<MatchSuggestedResponse> result = matchingService.getSuggested("bob@test.com");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSkillId()).isEqualTo(20L);
        assertThat(result.get(0).getSkillName()).isEqualTo("Java Spring Boot");
        assertThat(result.get(0).getOwnerId()).isEqualTo(2L);
    }

    @Test
    @DisplayName("Should not exclude skills rejected more than 24h ago")
    void shouldNotExcludeSkillsRejectedMoreThan24hAgo() {
        User bob = buildUser(1L, "bob@test.com");
        User alice = buildUser(2L, "alice@test.com");
        Skill bobWant = buildSkill(10L, bob, Skill.SkillType.WANT, "Learn Java");
        Skill aliceOffer = buildSkill(20L, alice, Skill.SkillType.OFFER, "Java Spring Boot");

        when(userRepository.findByEmail("bob@test.com")).thenReturn(Optional.of(bob));
        when(skillRepository.findByUserIdAndSkillType(1L, Skill.SkillType.WANT)).thenReturn(List.of(bobWant));
        when(skillRepository.findBySkillType(Skill.SkillType.OFFER)).thenReturn(List.of(aliceOffer));

        // No active exchange, and rejection was >24h ago (empty list)
        when(exchangeRepository.findActiveBySkillIds(eq(1L), eq(List.of(20L)), any()))
                .thenReturn(List.<Object[]>of());
        when(exchangeRepository.findRejectedSkillIdsAfter(eq(1L), eq(List.of(20L)), any()))
                .thenReturn(List.of());

        List<MatchSuggestedResponse> result = matchingService.getSuggested("bob@test.com");

        assertThat(result).hasSize(1);
    }

    @Test
    @DisplayName("Should limit results to 5")
    void shouldLimitResultsToFive() {
        User bob = buildUser(1L, "bob@test.com");
        Skill bobWant = buildSkill(10L, bob, Skill.SkillType.WANT, "Learn Programming");

        List<Skill> offers = new java.util.ArrayList<>();
        List<Long> offerIds = new java.util.ArrayList<>();
        for (long i = 20; i < 30; i++) {
            User owner = buildUser(i + 100, "owner" + i + "@test.com");
            Skill offer = buildSkill(i, owner, Skill.SkillType.OFFER, "Skill " + i);
            offers.add(offer);
            offerIds.add(i);
        }

        when(userRepository.findByEmail("bob@test.com")).thenReturn(Optional.of(bob));
        when(skillRepository.findByUserIdAndSkillType(1L, Skill.SkillType.WANT)).thenReturn(List.of(bobWant));
        when(skillRepository.findBySkillType(Skill.SkillType.OFFER)).thenReturn(offers);
        when(exchangeRepository.findActiveBySkillIds(eq(1L), eq(offerIds), any()))
                .thenReturn(List.<Object[]>of());
        when(exchangeRepository.findRejectedSkillIdsAfter(eq(1L), eq(offerIds), any()))
                .thenReturn(List.of());

        List<MatchSuggestedResponse> result = matchingService.getSuggested("bob@test.com");

        assertThat(result).hasSize(5);
    }
}
