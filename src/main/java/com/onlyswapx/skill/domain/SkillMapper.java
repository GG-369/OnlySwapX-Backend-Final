package com.onlyswapx.skill.domain;

import com.onlyswapx.skill.dto.SkillCreateRequest;
import com.onlyswapx.skill.dto.SkillDetailResponse;
import com.onlyswapx.skill.dto.SkillSummaryResponse;
import com.onlyswapx.user.domain.User;

public class SkillMapper {

    private SkillMapper() {}

    public static Skill toEntity(SkillCreateRequest request, User user) {
        return Skill.builder()
                .user(user)
                .name(request.getName())
                .description(request.getDescription())
                .category(request.getCategory())
                .skillType(request.getSkillType())
                .level(request.getLevel())
                .build();
    }

    public static SkillSummaryResponse toSummaryResponse(Skill skill) {
        return SkillSummaryResponse.builder()
                .id(skill.getId())
                .name(skill.getName())
                .skillType(skill.getSkillType())
                .category(skill.getCategory())
                .description(skill.getDescription())
                .level(skill.getLevel())
                .build();
    }

    public static SkillDetailResponse toDetailResponse(Skill skill) {
        return SkillDetailResponse.builder()
                .id(skill.getId())
                .userId(skill.getUser().getId())
                .userName(skill.getUser().getFullName())
                .name(skill.getName())
                .description(skill.getDescription())
                .category(skill.getCategory())
                .skillType(skill.getSkillType())
                .level(skill.getLevel())
                .build();
    }
}