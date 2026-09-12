package dev.harsh.chatterbox.room;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "room_members")
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomMember {

    @EmbeddedId
    private RoomMemberId id;

    @Column(name = "joined_at")
    private LocalDateTime joinedAt;

    @PrePersist
    protected void onCreate() {
        this.joinedAt = LocalDateTime.now();
    }
}
