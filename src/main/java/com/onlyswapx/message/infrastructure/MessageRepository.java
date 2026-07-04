package com.onlyswapx.message.infrastructure;

import com.onlyswapx.message.domain.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByExchangeIdOrderByCreatedAtAsc(Long exchangeId);

    @Modifying
    @Query(value = """
            DELETE FROM messages m
            WHERE m.sender_id = :userId
               OR m.exchange_id IN (
                   SELECT e.id FROM exchange_requests e
                   WHERE e.requester_id = :userId OR e.receiver_id = :userId
               )
            """, nativeQuery = true)
    int deleteRelatedToUser(@Param("userId") Long userId);
}
