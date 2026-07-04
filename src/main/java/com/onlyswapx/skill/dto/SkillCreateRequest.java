package com.onlyswapx.skill.dto;

import com.onlyswapx.skill.domain.Skill;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SkillCreateRequest {
    @NotBlank
    private String name;
    private String description;
    private String category;
    @NotNull
    private Skill.SkillType skillType;
    private Skill.SkillLevel level;
}
