package com.onlyswapx.skill.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DiscoverSkillDetails {
    private OwnerRatingDTO ownerRating;
    private ExchangeCheckDTO exchangeCheck;
}
