package com.onlyswapx.skill.domain;

import com.onlyswapx.exceptions.BusinessValidationException;
import com.onlyswapx.exceptions.ForbiddenOperationException;
import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.skill.dto.SkillCreateRequest;
import com.onlyswapx.skill.dto.SkillDetailResponse;
import com.onlyswapx.skill.dto.SkillSummaryResponse;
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
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SkillServiceTest {

    @Mock SkillRepository skillRepository;
    @Mock UserRepository userRepository;
    @Mock GeminiService geminiService;
    @Mock ExchangeRepository exchangeRepository;
    @InjectMocks SkillService skillService;

    private User buildUser(Long id) {
        return User.builder().id(id).email("u@test.com")
                .password("hash").fullName("Test").build();
    }

    private Skill buildSkill(Long id, User user) {
        return Skill.builder().id(id).user(user)
                .name("Java").skillType(Skill.SkillType.OFFER).build();
    }

    @Test
    @DisplayName("Should return skill response when skill created successfully")
    void shouldReturnSkillResponseWhenSkillCreatedSuccessfully() {
        User user = buildUser(1L);
        Skill saved = buildSkill(1L, user);
        when(userRepository.findByEmail("u@test.com")).thenReturn(Optional.of(user));
        when(skillRepository.save(any())).thenReturn(saved);
        when(geminiService.getEmbeddingAsync(any())).thenReturn(CompletableFuture.completedFuture(List.of()));

        SkillCreateRequest req = new SkillCreateRequest();
        req.setName("Java");
        req.setSkillType(Skill.SkillType.OFFER);

        SkillDetailResponse resp = skillService.create("u@test.com", req);

        assertThat(resp.getName()).isEqualTo("Java");
        assertThat(resp.getSkillType()).isEqualTo(Skill.SkillType.OFFER);
        verify(geminiService).getEmbeddingAsync(any());
    }

    @Test
    @DisplayName("Should return skill list when user has skills")
    void shouldReturnSkillListWhenUserHasSkills() {
        User user = buildUser(1L);
        when(userRepository.findByEmail("u@test.com")).thenReturn(Optional.of(user));
        when(skillRepository.findByUserId(1L)).thenReturn(List.of(buildSkill(1L, user)));

        List<SkillSummaryResponse> result = skillService.getMySkills("u@test.com");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Java");
    }

    @Test
    @DisplayName("Should delete skill when user is owner and no active exchanges")
    void shouldDeleteSkillWhenUserIsOwner() {
        User user = buildUser(1L);
        Skill skill = buildSkill(1L, user);
        when(skillRepository.findById(1L)).thenReturn(Optional.of(skill));
        when(userRepository.findByEmail("u@test.com")).thenReturn(Optional.of(user));
        when(exchangeRepository.existsBySkillIdAndStatusIn(1L,
                List.of(ExchangeRequest.ExchangeStatus.PENDING, ExchangeRequest.ExchangeStatus.ACCEPTED)))
                .thenReturn(false);

        skillService.delete(1L, "u@test.com");

        verify(skillRepository).delete(skill);
    }

    @Test
    @DisplayName("Should throw BusinessValidationException when deleting skill with active exchanges")
    void shouldThrowWhenDeletingSkillWithActiveExchanges() {
        User user = buildUser(1L);
        Skill skill = buildSkill(1L, user);
        when(skillRepository.findById(1L)).thenReturn(Optional.of(skill));
        when(userRepository.findByEmail("u@test.com")).thenReturn(Optional.of(user));
        when(exchangeRepository.existsBySkillIdAndStatusIn(1L,
                List.of(ExchangeRequest.ExchangeStatus.PENDING, ExchangeRequest.ExchangeStatus.ACCEPTED)))
                .thenReturn(true);

        assertThatThrownBy(() -> skillService.delete(1L, "u@test.com"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("active exchanges");

        verify(skillRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Should throw ForbiddenOperationException when deleting another users skill")
    void shouldThrowForbiddenWhenDeletingAnotherUsersSkill() {
        User owner = buildUser(1L);
        User other = buildUser(2L);
        other.setEmail("other@test.com");
        Skill skill = buildSkill(1L, owner);
        when(skillRepository.findById(1L)).thenReturn(Optional.of(skill));
        when(userRepository.findByEmail("other@test.com")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> skillService.delete(1L, "other@test.com"))
                .isInstanceOf(ForbiddenOperationException.class);

        verify(skillRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when skill does not exist")
    void shouldThrowResourceNotFoundWhenSkillDoesNotExist() {
        when(skillRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> skillService.delete(99L, "u@test.com"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
