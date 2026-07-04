package com.onlyswapx.skill.dto;

import com.onlyswapx.skill.domain.Skill;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class SkillDetailResponse {
    private Long id;
    private Long userId;
    private String userName;
    private String name;
    private String description;
    private String category;
    private Skill.SkillType skillType;
    private Skill.SkillLevel level;
}
