package com.onlyswapx.credit.infrastructure;

import com.onlyswapx.credit.domain.CreditTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;


public interface CreditTransactionRepository extends JpaRepository<CreditTransaction, Long> {
    List<CreditTransaction> findBySessionId(Long sessionId);
    @Query("SELECT t FROM CreditTransaction t WHERE t.fromUser.id = :userId OR t.toUser.id = :userId ORDER BY t.createdAt DESC")
    List<CreditTransaction> findByUserId(@Param("userId") Long userId);

    @Modifying
    @Query(value = """
            DELETE FROM credit_transactions ct
            WHERE ct.from_user_id = :userId
               OR ct.to_user_id = :userId
               OR ct.session_id IN (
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
