package com.onlyswapx.skill.domain;

import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.skill.dto.MatchSuggestedResponse;
import com.onlyswapx.skill.infrastructure.SkillRepository;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MatchingService {
    private final SkillRepository skillRepository;
    private final UserRepository userRepository;
    private final ExchangeRepository exchangeRepository;

    private static final int SUGGESTION_LIMIT = 5;

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<MatchSuggestedResponse> getSuggested(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<MatchSuggestedResponse> learnMatches = computeLearnMatches(user);
        List<MatchSuggestedResponse> teachMatches = computeTeachMatches(user);

        List<MatchSuggestedResponse> combined = new ArrayList<>();
        combined.addAll(learnMatches);
        combined.addAll(teachMatches);

        return filterAndLimit(combined, user.getId());
    }

    private List<MatchSuggestedResponse> computeLearnMatches(User user) {
        List<Skill> wantSkills = skillRepository.findByUserIdAndSkillType(user.getId(), Skill.SkillType.WANT);
        List<Skill> offerSkills = skillRepository.findBySkillType(Skill.SkillType.OFFER);

        List<Skill> offerWithEmbeddings = offerSkills.stream()
                .filter(s -> !s.getEmbedding().isEmpty() && !s.getUser().getId().equals(user.getId()))
                .toList();

        if (wantSkills.isEmpty() || offerWithEmbeddings.isEmpty()) {
            return List.of();
        }

        List<MatchSuggestedResponse> matches = new ArrayList<>();

        for (Skill want : wantSkills) {
            if (want.getEmbedding().isEmpty()) continue;

            for (Skill offer : offerWithEmbeddings) {
                double similarity = cosineSimilarity(want.getEmbedding(), offer.getEmbedding());
                int score = (int) Math.round(Math.max(0, similarity) * 100);

                if (score > 0) {
                    matches.add(MatchSuggestedResponse.builder()
                            .skillId(offer.getId())
                            .skillName(offer.getName())
                            .skillDescription(offer.getDescription())
                            .category(offer.getCategory())
                            .skillType(offer.getSkillType().name())
                            .level(offer.getLevel() != null ? offer.getLevel().name() : null)
                            .ownerId(offer.getUser().getId())
                            .ownerName(offer.getUser().getFullName())
                            .score(score)
                            .build());
                }
            }
        }

        return matches;
    }

    private List<MatchSuggestedResponse> computeTeachMatches(User user) {
        List<Skill> offerSkills = skillRepository.findByUserIdAndSkillType(user.getId(), Skill.SkillType.OFFER);
        List<Skill> wantSkills = skillRepository.findBySkillType(Skill.SkillType.WANT);

        List<Skill> wantWithEmbeddings = wantSkills.stream()
                .filter(s -> !s.getEmbedding().isEmpty() && !s.getUser().getId().equals(user.getId()))
                .toList();

        if (offerSkills.isEmpty() || wantWithEmbeddings.isEmpty()) {
            return List.of();
        }

        List<MatchSuggestedResponse> matches = new ArrayList<>();

        for (Skill offer : offerSkills) {
            if (offer.getEmbedding().isEmpty()) continue;

            for (Skill want : wantWithEmbeddings) {
                double similarity = cosineSimilarity(offer.getEmbedding(), want.getEmbedding());
                int score = (int) Math.round(Math.max(0, similarity) * 100);

                if (score > 0) {
                    matches.add(MatchSuggestedResponse.builder()
                            .skillId(want.getId())
                            .skillName(want.getName())
                            .skillDescription(want.getDescription())
                            .category(want.getCategory())
                            .skillType(want.getSkillType().name())
                            .level(want.getLevel() != null ? want.getLevel().name() : null)
                            .ownerId(want.getUser().getId())
                            .ownerName(want.getUser().getFullName())
                            .score(score)
                            .build());
                }
            }
        }

        return matches;
    }

    private List<MatchSuggestedResponse> filterAndLimit(List<MatchSuggestedResponse> matches, Long userId) {
        if (matches.isEmpty()) {
            return List.of();
        }

        List<MatchSuggestedResponse> deduped = matches.stream()
                .collect(Collectors.groupingBy(
                        MatchSuggestedResponse::getSkillId,
                        Collectors.maxBy(Comparator.comparingInt(MatchSuggestedResponse::getScore))
                ))
                .values().stream()
                .map(Optional::get)
                .sorted(Comparator.comparingInt(MatchSuggestedResponse::getScore).reversed())
                .toList();

        if (deduped.isEmpty()) {
            return List.of();
        }

        List<Long> candidateSkillIds = deduped.stream()
                .map(MatchSuggestedResponse::getSkillId)
                .toList();

        Set<Long> activeSkillIds = exchangeRepository
                .findActiveBySkillIds(userId, candidateSkillIds,
                        List.of(ExchangeRequest.ExchangeStatus.PENDING, ExchangeRequest.ExchangeStatus.ACCEPTED))
                .stream()
                .map(obj -> (Long) obj[0])
                .collect(Collectors.toSet());

        Set<Long> recentRejectedSkillIds = new HashSet<>(exchangeRepository
                .findRejectedSkillIdsAfter(userId, candidateSkillIds,
                        java.time.LocalDateTime.now().minusHours(24)));

        return deduped.stream()
                .filter(m -> !activeSkillIds.contains(m.getSkillId()))
                .filter(m -> !recentRejectedSkillIds.contains(m.getSkillId()))
                .limit(SUGGESTION_LIMIT)
                .collect(Collectors.toList());
    }

    public static double cosineSimilarity(List<Double> a, List<Double> b) {
        int size = Math.min(a.size(), b.size());
        if (size == 0) return 0.0;

        double dot = 0.0, normA = 0.0, normB = 0.0;
        for (int i = 0; i < size; i++) {
            dot += a.get(i) * b.get(i);
            normA += a.get(i) * a.get(i);
            normB += b.get(i) * b.get(i);
        }
        if (normA == 0.0 || normB == 0.0) return 0.0;
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
