package com.onlyswapx.skill.dto;

import com.onlyswapx.skill.domain.Skill;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class SkillSummaryResponse {
    private Long id;
    private String name;
    private Skill.SkillType skillType;
    private String category;
    private String description;
    private Skill.SkillLevel level;
}
