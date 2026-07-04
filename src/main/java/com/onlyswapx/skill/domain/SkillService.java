package com.onlyswapx.skill.domain;

import com.onlyswapx.exceptions.BusinessValidationException;
import com.onlyswapx.exceptions.ForbiddenOperationException;
import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.review.infrastructure.ReviewRepository;
import com.onlyswapx.skill.dto.*;
import com.onlyswapx.skill.infrastructure.SkillRepository;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.*;

@Service
@RequiredArgsConstructor
public class SkillService {
    private final SkillRepository skillRepository;
    private final UserRepository userRepository;
    private final GeminiService geminiService;
    private final ReviewRepository reviewRepository;
    private final ExchangeRepository exchangeRepository;

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public SkillDetailResponse create(String userEmail, SkillCreateRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Skill skill = SkillMapper.toEntity(request, user);
        Skill saved = skillRepository.save(skill);

        generateEmbeddingAsync(saved);

        return SkillMapper.toDetailResponse(saved);
    }

    @Transactional(readOnly = true)
    public SkillDetailResponse findById(Long id) {
        Skill skill = skillRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found"));
        return SkillMapper.toDetailResponse(skill);
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<SkillSummaryResponse> getMySkills(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return skillRepository.findByUserId(user.getId())
                .stream().map(SkillMapper::toSummaryResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SkillSummaryResponse> getSkillsByUserId(Long userId) {
        return skillRepository.findByUserId(userId)
                .stream().map(SkillMapper::toSummaryResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<SkillDetailResponse> getAllSkills(int page, int size, String skillType, String category, Long excludeUserId) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Skill> skills;
        if (excludeUserId != null) {
            if (skillType != null && category != null) {
                skills = skillRepository.findBySkillTypeAndCategoryExcludingUser(
                        Skill.SkillType.valueOf(skillType.toUpperCase()), category, excludeUserId, pageable);
            } else if (skillType != null) {
                skills = skillRepository.findBySkillTypeExcludingUser(
                        Skill.SkillType.valueOf(skillType.toUpperCase()), excludeUserId, pageable);
            } else if (category != null) {
                skills = skillRepository.findByCategoryExcludingUser(category, excludeUserId, pageable);
            } else {
                skills = skillRepository.findAllExcludingUser(excludeUserId, pageable);
            }
        } else {
            if (skillType != null && category != null) {
                skills = skillRepository.findBySkillTypeAndCategory(
                        Skill.SkillType.valueOf(skillType.toUpperCase()), category, pageable);
            } else if (skillType != null) {
                skills = skillRepository.findBySkillType(
                        Skill.SkillType.valueOf(skillType.toUpperCase()), pageable);
            } else if (category != null) {
                skills = skillRepository.findByCategory(category, pageable);
            } else {
                skills = skillRepository.findAll(pageable);
            }
        }
        return skills.map(SkillMapper::toDetailResponse);
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public SkillDetailResponse update(Long skillId, String userEmail, SkillUpdateRequest request) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found"));
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!skill.getUser().getId().equals(user.getId())) {
            throw new ForbiddenOperationException("Not authorized to update this skill");
        }

        boolean textChanged = false;
        if (request.getName() != null) { skill.setName(request.getName()); textChanged = true; }
        if (request.getDescription() != null) { skill.setDescription(request.getDescription()); textChanged = true; }
        if (request.getCategory() != null) skill.setCategory(request.getCategory());
        if (request.getLevel() != null) skill.setLevel(request.getLevel());

        Skill saved = skillRepository.save(skill);
        if (textChanged) generateEmbeddingAsync(saved);

        return SkillMapper.toDetailResponse(saved);
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public void delete(Long skillId, String userEmail) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill not found"));
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        boolean isAdmin = "ADMIN".equals(user.getRole());
        if (!isAdmin && !skill.getUser().getId().equals(user.getId())) {
            throw new ForbiddenOperationException("Not authorized");
        }
        boolean hasActive = exchangeRepository.existsBySkillIdAndStatusIn(
                skillId, List.of(ExchangeRequest.ExchangeStatus.PENDING, ExchangeRequest.ExchangeStatus.ACCEPTED));
        if (hasActive) {
            throw new BusinessValidationException(
                    "Cannot delete skill with active exchanges. End or cancel them first.");
        }
        skillRepository.delete(skill);
    }

    @Transactional(readOnly = true)
    public Map<Long, DiscoverSkillDetails> getDiscoverBatch(List<Long> skillIds, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<Skill> skills = skillRepository.findAllById(skillIds);
        Map<Long, Long> skillToUser = new HashMap<>();
        for (Skill skill : skills) {
            skillToUser.put(skill.getId(), skill.getUser().getId());
        }
        List<Long> userIds = skillToUser.values().stream().distinct().toList();

        Map<Long, double[]> ratingMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<Object[]> ratingRows = reviewRepository.findBatchRoleStats(userIds);
            for (Object[] row : ratingRows) {
                Long userId = ((Number) row[0]).longValue();
                double teacherAvg = ((Number) row[1]).doubleValue();
                long teacherCount = ((Number) row[2]).longValue();
                double studentAvg = ((Number) row[3]).doubleValue();
                long studentCount = ((Number) row[4]).longValue();
                ratingMap.put(userId, new double[]{teacherAvg, teacherCount, studentAvg, studentCount});
            }
        }

        Map<Long, ExchangeRequest.ExchangeStatus> exchangeMap = new HashMap<>();
        if (!skillIds.isEmpty()) {
            var statuses = List.of(ExchangeRequest.ExchangeStatus.PENDING, ExchangeRequest.ExchangeStatus.ACCEPTED);
            List<Object[]> exchangeRows = exchangeRepository.findActiveBySkillIds(user.getId(), skillIds, statuses);
            for (Object[] row : exchangeRows) {
                Long skillId = ((Number) row[0]).longValue();
                ExchangeRequest.ExchangeStatus status = (ExchangeRequest.ExchangeStatus) row[1];
                exchangeMap.put(skillId, status);
            }
        }

        Map<Long, DiscoverSkillDetails> result = new HashMap<>();
        for (Skill skill : skills) {
            Long ownerId = skillToUser.get(skill.getId());
            double[] stats = ratingMap.get(ownerId);
            OwnerRatingDTO relevantRating = null;
            if (stats != null) {
                if (skill.getSkillType() == Skill.SkillType.OFFER && (long) stats[1] > 0) {
                    relevantRating = OwnerRatingDTO.builder()
                            .average(stats[0]).count((long) stats[1]).role("TEACHER").build();
                } else if (skill.getSkillType() == Skill.SkillType.WANT && (long) stats[3] > 0) {
                    relevantRating = OwnerRatingDTO.builder()
                            .average(stats[2]).count((long) stats[3]).role("STUDENT").build();
                }
            }

            ExchangeRequest.ExchangeStatus exStatus = exchangeMap.get(skill.getId());
            ExchangeCheckDTO exCheck = exStatus != null
                    ? ExchangeCheckDTO.builder().exists(true).status(exStatus.name()).build()
                    : null;

            result.put(skill.getId(), DiscoverSkillDetails.builder()
                    .ownerRating(relevantRating)
                    .exchangeCheck(exCheck)
                    .build());
        }
        return result;
    }

    private void generateEmbeddingAsync(Skill skill) {
        String text = skill.getName();
        if (skill.getDescription() != null && !skill.getDescription().isBlank()) {
            text += " " + skill.getDescription();
        }
        geminiService.getEmbeddingAsync(text).thenAccept(embedding -> {
            if (!embedding.isEmpty()) {
                skill.setEmbedding(embedding);
                skillRepository.save(skill);
            }
        });
    }

    @Transactional
    public int backfillEmbeddings() {
        List<Skill> skills = skillRepository.findAll();
        int count = 0;
        for (Skill skill : skills) {
            if (skill.getEmbedding() == null || skill.getEmbedding().isEmpty()) {
                generateEmbeddingAsync(skill);
                count++;
            }
        }
        return count;
    }
}
