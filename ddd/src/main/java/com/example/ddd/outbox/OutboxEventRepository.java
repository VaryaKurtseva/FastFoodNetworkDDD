package com.example.ddd.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findByProcessedFalseOrderByIdAsc();

    /**
     * Атомарный захват события: помечаем processingStartedAt только если событие
     * ещё не обработано и не захвачено другим Relay-ем (или захват устарел).
     * Возвращает количество захваченных строк (1 — успех, 0 — уже занято).
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE OutboxEvent e
        SET e.processingStartedAt = :now
        WHERE e.id = :id
          AND e.processed = false
          AND (e.processingStartedAt IS NULL OR e.processingStartedAt < :staleBefore)
        """)
    int claim(@Param("id") Long id,
              @Param("now") LocalDateTime now,
              @Param("staleBefore") LocalDateTime staleBefore);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE OutboxEvent e
        SET e.processed = true, e.processedAt = :now
        WHERE e.id = :id
        """)
    int markProcessed(@Param("id") Long id, @Param("now") LocalDateTime now);
}