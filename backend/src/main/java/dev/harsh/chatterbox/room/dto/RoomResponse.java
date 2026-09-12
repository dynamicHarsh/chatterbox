package dev.harsh.chatterbox.room.dto;

import dev.harsh.chatterbox.room.Room;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomResponse {

    private Long id;
    private String name;
    private String type;
    private LocalDateTime createdAt;
    private int memberCount;

    public static RoomResponse from(Room room, int memberCount) {
        return RoomResponse.builder()
                .id(room.getId())
                .name(room.getName())
                .type(room.getType())
                .createdAt(room.getCreatedAt())
                .memberCount(memberCount)
                .build();
    }
}
