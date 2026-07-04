package com.onlyswapx.skill.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MatchSuggestedResponse {
    private Long skillId;
    private String skillName;
    private String skillDescription;
    private String category;
    private String skillType;
    private String level;
    private Long ownerId;
    private String ownerName;
    private int score;
}
