package com.onlyswapx.skill.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class OwnerRatingDTO {
    private double average;
    private long count;
    private String role;
}
