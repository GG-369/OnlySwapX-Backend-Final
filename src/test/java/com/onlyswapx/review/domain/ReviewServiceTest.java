package com.onlyswapx.review.domain;

import com.onlyswapx.exceptions.BusinessValidationException;
import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.review.dto.ReviewCreateRequest;
import com.onlyswapx.review.dto.ReviewDetailResponse;
import com.onlyswapx.review.dto.ReviewSummaryResponse;
import com.onlyswapx.review.infrastructure.ReviewRepository;
import com.onlyswapx.session.domain.Session;
import com.onlyswapx.session.infrastructure.SessionRepository;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock ReviewRepository reviewRepository;
    @Mock SessionRepository sessionRepository;
    @Mock UserRepository userRepository;

    @InjectMocks ReviewService reviewService;

    private User reviewer;
    private User reviewed;
    private Session session;
    private ReviewCreateRequest request;

    @BeforeEach
    void setUp() {
        reviewer = User.builder().id(1L).email("reviewer@test.com").fullName("Reviewer").build();
        reviewed = User.builder().id(2L).email("reviewed@test.com").fullName("Reviewed").build();
        session = Session.builder().id(10L).status(Session.SessionStatus.COMPLETED).build();
        request = new ReviewCreateRequest();
        request.setSessionId(10L);
        request.setReviewedId(2L);
        request.setRating(5);
        request.setComment("Excellent");
    }

    @Test
    @DisplayName("Should create review when session is completed")
    void shouldCreateReviewWhenSessionIsCompleted() {
        when(userRepository.findByEmail("reviewer@test.com")).thenReturn(Optional.of(reviewer));
        when(userRepository.findById(2L)).thenReturn(Optional.of(reviewed));
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));
        when(reviewRepository.save(any())).thenAnswer(i -> {
            Review r = i.getArgument(0);
            r.setId(100L);
            return r;
        });

        ReviewDetailResponse response = reviewService.create("reviewer@test.com", request);

        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getRating()).isEqualTo(5);
    }

    @Test
    @DisplayName("Should throw BusinessValidation when session is not completed")
    void shouldThrowBusinessValidationWhenSessionIsNotCompleted() {
        session.setStatus(Session.SessionStatus.SCHEDULED);
        when(userRepository.findByEmail("reviewer@test.com")).thenReturn(Optional.of(reviewer));
        when(userRepository.findById(2L)).thenReturn(Optional.of(reviewed));
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> reviewService.create("reviewer@test.com", request))
                .isInstanceOf(BusinessValidationException.class);
    }

    @Test
    @DisplayName("Should throw ResourceNotFound when reviewer does not exist")
    void shouldThrowResourceNotFoundWhenReviewerDoesNotExist() {
        when(userRepository.findByEmail("ghost@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.create("ghost@test.com", request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should return reviews when user has been reviewed")
    void shouldReturnReviewsWhenUserHasBeenReviewed() {
        User teacher = User.builder().id(2L).email("teacher@test.com").fullName("Teacher").build();
        User student = User.builder().id(3L).email("student@test.com").fullName("Student").build();
        Session reviewSession = Session.builder().id(10L).status(Session.SessionStatus.COMPLETED)
                .teacher(teacher).student(student).build();
        Review r = Review.builder().id(1L).session(reviewSession).reviewer(reviewer)
                .reviewed(reviewed).rating(4).build();
        when(reviewRepository.findByReviewedId(2L)).thenReturn(List.of(r));

        List<ReviewSummaryResponse> result = reviewService.getByUser(2L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getRating()).isEqualTo(4);
        assertThat(result.get(0).getRoleContext()).isEqualTo("TEACHER");
    }

    @Test
    @DisplayName("Should return average rating when user has reviews")
    void shouldReturnAverageRatingWhenUserHasReviews() {
        when(reviewRepository.findAverageRatingByUserId(2L)).thenReturn(4.5);

        Double avg = reviewService.getAverageRating(2L);

        assertThat(avg).isEqualTo(4.5);
    }

    @Test
    @DisplayName("Should return role ratings for user")
    void shouldReturnRoleRatingsForUser() {
        when(reviewRepository.findTeacherRatingStats(2L)).thenReturn(new Object[]{4.8, 12L});
        when(reviewRepository.findStudentRatingStats(2L)).thenReturn(new Object[]{4.6, 8L});

        var result = reviewService.getRoleRatings(2L);

        assertThat(result).containsKey("asTeacher");
        assertThat(result).containsKey("asStudent");
        assertThat(result.get("asTeacher").get("average")).isEqualTo(4.8);
        assertThat(result.get("asTeacher").get("count")).isEqualTo(12L);
        assertThat(result.get("asStudent").get("average")).isEqualTo(4.6);
        assertThat(result.get("asStudent").get("count")).isEqualTo(8L);
    }

    @Test
    @DisplayName("Should return zero role ratings when user has no reviews")
    void shouldReturnZeroRoleRatingsWhenUserHasNoReviews() {
        when(reviewRepository.findTeacherRatingStats(2L)).thenReturn(new Object[]{0.0, 0L});
        when(reviewRepository.findStudentRatingStats(2L)).thenReturn(new Object[]{0.0, 0L});

        var result = reviewService.getRoleRatings(2L);

        assertThat(result.get("asTeacher").get("count")).isEqualTo(0L);
        assertThat(result.get("asStudent").get("count")).isEqualTo(0L);
    }

    @Test
    @DisplayName("Should handle null average in role ratings")
    void shouldHandleNullAverageInRoleRatings() {
        when(reviewRepository.findTeacherRatingStats(2L)).thenReturn(new Object[]{null, 0L});
        when(reviewRepository.findStudentRatingStats(2L)).thenReturn(new Object[]{null, 0L});

        var result = reviewService.getRoleRatings(2L);

        assertThat(result.get("asTeacher").get("average")).isEqualTo(0.0);
        assertThat(result.get("asStudent").get("average")).isEqualTo(0.0);
    }
}
