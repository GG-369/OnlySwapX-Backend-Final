package com.onlyswapx.review.infrastructure;

import com.onlyswapx.review.domain.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByReviewedId(Long reviewedId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.reviewed.id = :userId")
    Double findAverageRatingByUserId(@Param("userId") Long userId);

    @Query("SELECT COALESCE(AVG(r.rating), 0.0), COUNT(r) FROM Review r WHERE r.reviewed.id = :userId AND r.session.teacher.id = :userId")
    Object[] findTeacherRatingStats(@Param("userId") Long userId);

    @Query("SELECT COALESCE(AVG(r.rating), 0.0), COUNT(r) FROM Review r WHERE r.reviewed.id = :userId AND r.session.student.id = :userId")
    Object[] findStudentRatingStats(@Param("userId") Long userId);

    @Query("SELECT r.reviewed.id, " +
           "COALESCE(AVG(CASE WHEN r.session.teacher.id = r.reviewed.id THEN r.rating END), 0.0), " +
           "COUNT(CASE WHEN r.session.teacher.id = r.reviewed.id THEN 1 END), " +
           "COALESCE(AVG(CASE WHEN r.session.student.id = r.reviewed.id THEN r.rating END), 0.0), " +
           "COUNT(CASE WHEN r.session.student.id = r.reviewed.id THEN 1 END) " +
           "FROM Review r WHERE r.reviewed.id IN :userIds GROUP BY r.reviewed.id")
    List<Object[]> findBatchRoleStats(@Param("userIds") List<Long> userIds);

    boolean existsBySessionIdAndReviewerId(Long sessionId, Long reviewerId);

    @Modifying
    @Query(value = """
            DELETE FROM reviews r
            WHERE r.reviewer_id = :userId
               OR r.reviewed_id = :userId
               OR r.session_id IN (
                   SELECT s.id FROM sessions s
                   WHERE s.teacher_id = :userId
                      OR s.student_id = :userId
                      OR s.created_by_id = :userId
                      OR s.exchange_id IN (
                          SELECT e.id FROM exchange_requests e
                          WHERE e.requester_id = :userId OR e.receiver_id = :userId
                      )
               )
            """, nativeQuery = true)
    int deleteRelatedToUser(@Param("userId") Long userId);
}
