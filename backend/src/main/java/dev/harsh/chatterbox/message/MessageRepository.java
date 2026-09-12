package dev.harsh.chatterbox.message;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    List<Message> findByRoomIdOrderByCreatedAtDesc(Long roomId, Pageable pageable);

    @Query("SELECT m FROM Message m WHERE m.roomId = :roomId AND m.createdAt < :cursor ORDER BY m.createdAt DESC")
    List<Message> findByRoomIdAndCreatedAtBefore(
            @Param("roomId") Long roomId,
            @Param("cursor") LocalDateTime cursor,
            Pageable pageable);
}
