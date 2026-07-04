package com.onlyswapx.review.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ReviewSummaryResponse {
    private Long id;
    private Long reviewerId;
    private String reviewerName;
    private Integer rating;
    private String comment;
    private String roleContext;
}
