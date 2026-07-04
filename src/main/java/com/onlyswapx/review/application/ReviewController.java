package com.onlyswapx.review.application;

import com.onlyswapx.review.domain.ReviewService;
import com.onlyswapx.review.dto.ReviewCreateRequest;
import com.onlyswapx.review.dto.ReviewDetailResponse;
import com.onlyswapx.review.dto.ReviewSummaryResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class ReviewController {
    private final ReviewService reviewService;

    @PostMapping
    public ResponseEntity<ReviewDetailResponse> create(
            @Valid @RequestBody ReviewCreateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.create(userDetails.getUsername(), request));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<ReviewSummaryResponse>> getByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(reviewService.getByUser(userId));
    }

    @GetMapping("/user/{userId}/rating")
    public ResponseEntity<Map<String, Double>> getAvgRating(@PathVariable Long userId) {
        return ResponseEntity.ok(Map.of("averageRating",
                reviewService.getAverageRating(userId) != null
                        ? reviewService.getAverageRating(userId) : 0.0));
    }

    @GetMapping("/user/{userId}/role-ratings")
    public ResponseEntity<Map<String, Map<String, Object>>> getRoleRatings(@PathVariable Long userId) {
        return ResponseEntity.ok(reviewService.getRoleRatings(userId));
    }
}
