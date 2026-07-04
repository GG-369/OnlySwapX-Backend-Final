package com.onlyswapx.skill.dto;

import com.onlyswapx.skill.domain.Skill;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SkillUpdateRequest {
    private String name;
    private String description;
    private String category;
    private Skill.SkillLevel level;
}
