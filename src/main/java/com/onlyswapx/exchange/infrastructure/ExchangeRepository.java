package com.onlyswapx.exchange.infrastructure;

import com.onlyswapx.exchange.domain.ExchangeRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ExchangeRepository extends JpaRepository<ExchangeRequest, Long> {
    Page<ExchangeRequest> findByRequesterIdOrReceiverId(Long requesterId, Long receiverId, Pageable pageable);

    boolean existsByRequesterIdAndReceiverIdAndSkillIdAndStatusIn(
            Long requesterId, Long receiverId, Long skillId, List<ExchangeRequest.ExchangeStatus> statuses);

    @Query("SELECT COUNT(e) FROM ExchangeRequest e WHERE e.requester.id = :requesterId AND e.createdAt >= :since")
    long countByRequesterIdAndCreatedAtAfter(@Param("requesterId") Long requesterId, @Param("since") LocalDateTime since);

    boolean existsBySkillIdAndStatusIn(
            Long skillId, List<ExchangeRequest.ExchangeStatus> statuses);

    ExchangeRequest findTopByRequesterIdAndReceiverIdAndSkillIdOrderByCreatedAtDesc(
            Long requesterId, Long receiverId, Long skillId);

    @Query("SELECT e.skillId, e.status FROM ExchangeRequest e " +
           "WHERE e.skillId IN :skillIds " +
           "AND (e.requester.id = :userId OR e.receiver.id = :userId) " +
           "AND e.status IN :statuses")
    List<Object[]> findActiveBySkillIds(
            @Param("userId") Long userId,
            @Param("skillIds") List<Long> skillIds,
            @Param("statuses") List<ExchangeRequest.ExchangeStatus> statuses);

    @Query("SELECT e.skillId FROM ExchangeRequest e " +
           "WHERE e.skillId IN :skillIds " +
           "AND (e.requester.id = :userId OR e.receiver.id = :userId) " +
           "AND e.status = 'REJECTED' " +
           "AND e.createdAt >= :since")
    List<Long> findRejectedSkillIdsAfter(
            @Param("userId") Long userId,
            @Param("skillIds") List<Long> skillIds,
            @Param("since") LocalDateTime since);

    @Modifying
    @Query(value = """
            DELETE FROM exchange_requests e
            WHERE e.requester_id = :userId OR e.receiver_id = :userId
            """, nativeQuery = true)
    int deleteRelatedToUser(@Param("userId") Long userId);
}
