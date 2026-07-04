package com.onlyswapx.review.domain;

import com.onlyswapx.review.dto.ReviewCreateRequest;
import com.onlyswapx.review.dto.ReviewDetailResponse;
import com.onlyswapx.review.dto.ReviewSummaryResponse;
import com.onlyswapx.session.domain.Session;
import com.onlyswapx.user.domain.User;

public class ReviewMapper {

    private ReviewMapper() {}

    public static Review toEntity(ReviewCreateRequest request, User reviewer, User reviewed, Session session) {
        return Review.builder()
                .session(session)
                .reviewer(reviewer)
                .reviewed(reviewed)
                .rating(request.getRating())
                .comment(request.getComment())
                .build();
    }

    public static ReviewSummaryResponse toSummaryResponse(Review review) {
        return toSummaryResponse(review, null);
    }

    public static ReviewSummaryResponse toSummaryResponse(Review review, String roleContext) {
        return ReviewSummaryResponse.builder()
                .id(review.getId())
                .reviewerId(review.getReviewer().getId())
                .reviewerName(review.getReviewer().getFullName())
                .rating(review.getRating())
                .comment(review.getComment())
                .roleContext(roleContext)
                .build();
    }

    public static ReviewDetailResponse toDetailResponse(Review review) {
        return ReviewDetailResponse.builder()
                .id(review.getId())
                .sessionId(review.getSession().getId())
                .reviewerId(review.getReviewer().getId())
                .reviewerName(review.getReviewer().getFullName())
                .reviewedId(review.getReviewed().getId())
                .reviewedName(review.getReviewed().getFullName())
                .rating(review.getRating())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .build();
    }
}
