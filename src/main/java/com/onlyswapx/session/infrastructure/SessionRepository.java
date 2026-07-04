package com.onlyswapx.session.infrastructure;

import com.onlyswapx.session.domain.Session;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SessionRepository extends JpaRepository<Session, Long> {
    List<Session> findByTeacherId(Long teacherId);
    List<Session> findByStudentId(Long studentId);

    @Query("SELECT COUNT(s) FROM Session s WHERE s.exchange.id = :exchangeId AND s.createdAt >= :since")
    long countByExchangeIdAndCreatedAtAfter(@Param("exchangeId") Long exchangeId, @Param("since") LocalDateTime since);

    @Query("SELECT s FROM Session s WHERE s.status = 'PROPOSED' AND s.createdAt < :deadline")
    List<Session> findExpiredProposals(@Param("deadline") LocalDateTime deadline);

    @Query("SELECT s FROM Session s WHERE s.status = 'SCHEDULED' AND s.confirmationDeadline < :now")
    List<Session> findExpiredScheduled(@Param("now") LocalDateTime now);

    @Modifying
    @Query(value = """
            DELETE FROM sessions s
            WHERE s.teacher_id = :userId
               OR s.student_id = :userId
               OR s.created_by_id = :userId
               OR s.exchange_id IN (
                   SELECT e.id FROM exchange_requests e
                   WHERE e.requester_id = :userId OR e.receiver_id = :userId
               )
            """, nativeQuery = true)
    int deleteRelatedToUser(@Param("userId") Long userId);
}
