package dev.harsh.chatterbox.room;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Long> {

    @Query("SELECT r FROM Room r JOIN RoomMember rm ON r.id = rm.id.roomId WHERE rm.id.userId = :userId")
    List<Room> findRoomsByUserId(@Param("userId") Long userId);

    @Query("SELECT r FROM Room r WHERE r.id NOT IN (SELECT rm.id.roomId FROM RoomMember rm WHERE rm.id.userId = :userId)")
    List<Room> findRoomsNotJoinedByUser(@Param("userId") Long userId);
}
