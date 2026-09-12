package dev.harsh.chatterbox.readreceipt;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "read_receipts")
@IdClass(ReadReceiptId.class)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReadReceipt {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Id
    @Column(name = "room_id")
    private Long roomId;

    @Column(name = "last_read_message_id")
    private Long lastReadMessageId;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
