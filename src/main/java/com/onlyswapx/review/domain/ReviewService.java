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
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final SessionRepository sessionRepository;
    private final UserRepository userRepository;

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public ReviewDetailResponse create(String reviewerEmail, ReviewCreateRequest request) {
        User reviewer = userRepository.findByEmail(reviewerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Reviewer not found"));
        User reviewed = userRepository.findById(request.getReviewedId())
                .orElseThrow(() -> new ResourceNotFoundException("User", request.getReviewedId()));
        Session session = sessionRepository.findById(request.getSessionId())
                .orElseThrow(() -> new ResourceNotFoundException("Session", request.getSessionId()));

        if (session.getStatus() != Session.SessionStatus.COMPLETED) {
            throw new BusinessValidationException("Can only review completed sessions");
        }

        Review review = ReviewMapper.toEntity(request, reviewer, reviewed, session);
        return ReviewMapper.toDetailResponse(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public List<ReviewSummaryResponse> getByUser(Long userId) {
        return reviewRepository.findByReviewedId(userId)
                .stream()
                .map(review -> {
                    String role = review.getSession().getTeacher().getId().equals(userId)
                            ? "TEACHER" : "STUDENT";
                    return ReviewMapper.toSummaryResponse(review, role);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public Double getAverageRating(Long userId) {
        return reviewRepository.findAverageRatingByUserId(userId);
    }

    @Transactional(readOnly = true)
    public java.util.Map<String, java.util.Map<String, Object>> getRoleRatings(Long userId) {
        Object[] teacherStats = unwrapStats(reviewRepository.findTeacherRatingStats(userId));
        Object[] studentStats = unwrapStats(reviewRepository.findStudentRatingStats(userId));

        java.util.Map<String, Object> asTeacher = new java.util.HashMap<>();
        asTeacher.put("average", teacherStats[0] != null ? teacherStats[0] : 0.0);
        asTeacher.put("count", ((Number) teacherStats[1]).longValue());

        java.util.Map<String, Object> asStudent = new java.util.HashMap<>();
        asStudent.put("average", studentStats[0] != null ? studentStats[0] : 0.0);
        asStudent.put("count", ((Number) studentStats[1]).longValue());

        java.util.Map<String, java.util.Map<String, Object>> result = new java.util.HashMap<>();
        result.put("asTeacher", asTeacher);
        result.put("asStudent", asStudent);
        return result;
    }

    private Object[] unwrapStats(Object[] rawStats) {
        if (rawStats == null || rawStats.length == 0) {
            return new Object[]{0.0, 0L};
        }
        if (rawStats.length == 1 && rawStats[0] instanceof Object[] nested) {
            return nested;
        }
        return rawStats;
    }
}
