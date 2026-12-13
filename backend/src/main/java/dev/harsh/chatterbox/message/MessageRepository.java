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

    @Query(value = "SELECT m.* FROM messages m " +
            "WHERE m.room_id = :roomId " +
            "AND m.search_vector @@ plainto_tsquery('english', :query) " +
            "ORDER BY ts_rank(m.search_vector, plainto_tsquery('english', :query)) DESC, m.created_at DESC " +
            "LIMIT :limit",
            nativeQuery = true)
    List<Message> searchInRoom(
            @Param("roomId") Long roomId,
            @Param("query") String query,
            @Param("limit") int limit);

    @Query(value = "(SELECT * FROM messages WHERE room_id = :roomId AND id <= :messageId ORDER BY id DESC LIMIT :half) " +
            "UNION ALL " +
            "(SELECT * FROM messages WHERE room_id = :roomId AND id > :messageId ORDER BY id ASC LIMIT :half)",
            nativeQuery = true)
    List<Message> findContextAround(
            @Param("roomId") Long roomId,
            @Param("messageId") Long messageId,
            @Param("half") int half);
}
