package com.onlyswapx.review.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.onlyswapx.exceptions.BusinessValidationException;
import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.review.domain.ReviewService;
import com.onlyswapx.review.dto.ReviewCreateRequest;
import com.onlyswapx.review.dto.ReviewDetailResponse;
import com.onlyswapx.review.dto.ReviewSummaryResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ReviewController.class)
@AutoConfigureMockMvc(addFilters = false)
class ReviewControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockitoBean ReviewService reviewService;

    private ReviewDetailResponse fakeReviewDetail() {
        return ReviewDetailResponse.builder()
                .id(1L).sessionId(1L)
                .reviewerId(1L).reviewerName("Reviewer")
                .reviewedId(2L).reviewedName("Reviewed")
                .rating(5).comment("Excellent!")
                .createdAt(LocalDateTime.now())
                .build();
    }

    private ReviewSummaryResponse fakeReviewSummary() {
        return ReviewSummaryResponse.builder()
                .id(1L).reviewerName("Reviewer")
                .rating(5).comment("Excellent!")
                .build();
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 201 when review created")
    void shouldReturn201WhenReviewCreated() throws Exception {
        when(reviewService.create(eq("u@test.com"), any())).thenReturn(fakeReviewDetail());

        ReviewCreateRequest req = new ReviewCreateRequest();
        req.setSessionId(1L);
        req.setReviewedId(2L);
        req.setRating(5);
        req.setComment("Excellent!");

        mockMvc.perform(post("/api/v1/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.comment").value("Excellent!"));
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 400 when session not completed")
    void shouldReturn400WhenSessionNotCompleted() throws Exception {
        when(reviewService.create(eq("u@test.com"), any()))
                .thenThrow(new BusinessValidationException("Can only review completed sessions"));

        ReviewCreateRequest req = new ReviewCreateRequest();
        req.setSessionId(1L); req.setReviewedId(2L); req.setRating(4);

        mockMvc.perform(post("/api/v1/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Can only review completed sessions"));
    }

    @Test
    @DisplayName("Should return 200 with review list for user")
    void shouldReturn200WithReviewListForUser() throws Exception {
        when(reviewService.getByUser(2L)).thenReturn(List.of(fakeReviewSummary()));

        mockMvc.perform(get("/api/v1/reviews/user/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rating").value(5));
    }

    @Test
    @DisplayName("Should return 200 with average rating")
    void shouldReturn200WithAverageRating() throws Exception {
        when(reviewService.getAverageRating(2L)).thenReturn(4.5);

        mockMvc.perform(get("/api/v1/reviews/user/2/rating"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(4.5));
    }

    @Test
    @WithMockUser(username = "u@test.com")
    @DisplayName("Should return 404 when session not found")
    void shouldReturn404WhenSessionNotFound() throws Exception {
        when(reviewService.create(eq("u@test.com"), any()))
                .thenThrow(new ResourceNotFoundException("Session", 99L));

        ReviewCreateRequest req = new ReviewCreateRequest();
        req.setSessionId(99L); req.setReviewedId(2L); req.setRating(3);

        mockMvc.perform(post("/api/v1/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Should return 200 with role ratings for user")
    void shouldReturn200WithRoleRatingsForUser() throws Exception {
        var asTeacher = java.util.Map.<String, Object>of("average", 4.8, "count", 12L);
        var asStudent = java.util.Map.<String, Object>of("average", 4.6, "count", 8L);
        java.util.Map<String, java.util.Map<String, Object>> roleRatings = java.util.Map.of(
                "asTeacher", asTeacher,
                "asStudent", asStudent
        );
        when(reviewService.getRoleRatings(2L)).thenReturn(roleRatings);

        mockMvc.perform(get("/api/v1/reviews/user/2/role-ratings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.asTeacher.average").value(4.8))
                .andExpect(jsonPath("$.asTeacher.count").value(12))
                .andExpect(jsonPath("$.asStudent.average").value(4.6))
                .andExpect(jsonPath("$.asStudent.count").value(8));
    }
}
