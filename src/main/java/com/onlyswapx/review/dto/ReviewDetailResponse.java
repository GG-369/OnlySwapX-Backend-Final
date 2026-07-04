package com.onlyswapx.review.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ReviewDetailResponse {
    private Long id;
    private Long sessionId;
    private Long reviewerId;
    private String reviewerName;
    private Long reviewedId;
    private String reviewedName;
    private Integer rating;
    private String comment;
    private LocalDateTime createdAt;
}
