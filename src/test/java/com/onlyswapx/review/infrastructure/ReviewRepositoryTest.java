package com.onlyswapx.review.infrastructure;

import com.onlyswapx.AbstractRepositoryTest;
import com.onlyswapx.exchange.domain.ExchangeRequest;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.review.domain.Review;
import com.onlyswapx.session.domain.Session;
import com.onlyswapx.session.infrastructure.SessionRepository;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReviewRepositoryTest extends AbstractRepositoryTest {

    @Autowired ReviewRepository reviewRepository;
    @Autowired UserRepository userRepository;
    @Autowired SessionRepository sessionRepository;
    @Autowired ExchangeRepository exchangeRepository;

    private User reviewer;
    private User reviewed;
    private Session session;

    @BeforeEach
    void setUp() {
        reviewRepository.deleteAll();
        sessionRepository.deleteAll();
        exchangeRepository.deleteAll();
        userRepository.deleteAll();

        reviewer = userRepository.save(User.builder()
                .email("reviewer@test.com").password("hash").fullName("Reviewer").build());
        reviewed = userRepository.save(User.builder()
                .email("reviewed@test.com").password("hash").fullName("Reviewed").build());

        ExchangeRequest exchange = exchangeRepository.save(ExchangeRequest.builder()
                .requester(reviewer).receiver(reviewed).message("").build());

        session = sessionRepository.save(Session.builder()
                .exchange(exchange).teacher(reviewed).student(reviewer).createdBy(reviewer)
                .topic("Java").scheduledAt(LocalDateTime.now().plusDays(1))
                .creditsAmount(5).status(Session.SessionStatus.COMPLETED).build());
    }

    private Review buildReview(int rating) {
        return Review.builder()
                .session(session).reviewer(reviewer).reviewed(reviewed)
                .rating(rating).comment("Good session").build();
    }

    @Test
    @DisplayName("Should return reviews when user has been reviewed")
    void shouldReturnReviewsWhenUserHasBeenReviewed() {
        reviewRepository.save(buildReview(4));

        List<Review> reviews = reviewRepository.findByReviewedId(reviewed.getId());

        assertThat(reviews).hasSize(1);
        assertThat(reviews.get(0).getRating()).isEqualTo(4);
    }

    @Test
    @DisplayName("Should return empty when user has no reviews")
    void shouldReturnEmptyWhenUserHasNoReviews() {
        List<Review> reviews = reviewRepository.findByReviewedId(reviewed.getId());
        assertThat(reviews).isEmpty();
    }

    @Test
    @DisplayName("Should return correct average rating when multiple reviews exist")
    void shouldReturnCorrectAverageRatingWhenMultipleReviewsExist() {
        // Necesitamos 2 sesiones distintas para 2 reviews (unique constraint session+reviewer)
        ExchangeRequest exchange2 = exchangeRepository.save(ExchangeRequest.builder()
                .requester(reviewer).receiver(reviewed).message("").build());
        Session session2 = sessionRepository.save(Session.builder()
                .exchange(exchange2).teacher(reviewed).student(reviewer).createdBy(reviewer)
                .topic("Python").scheduledAt(LocalDateTime.now().plusDays(2))
                .creditsAmount(3).status(Session.SessionStatus.COMPLETED).build());

        reviewRepository.save(buildReview(4));
        reviewRepository.save(Review.builder()
                .session(session2).reviewer(reviewer).reviewed(reviewed)
                .rating(2).comment("Ok").build());

        Double avg = reviewRepository.findAverageRatingByUserId(reviewed.getId());

        assertThat(avg).isEqualTo(3.0);
    }

    @Test
    @DisplayName("Should return null average when user has no reviews")
    void shouldReturnNullAverageWhenUserHasNoReviews() {
        Double avg = reviewRepository.findAverageRatingByUserId(reviewed.getId());
        assertThat(avg).isNull();
    }
}