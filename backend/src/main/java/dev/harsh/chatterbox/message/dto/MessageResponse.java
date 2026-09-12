package dev.harsh.chatterbox.message.dto;

import dev.harsh.chatterbox.message.Message;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageResponse {

    private Long id;
    private Long roomId;
    private Long senderId;
    private String senderUsername;
    private String content;
    private LocalDateTime createdAt;

    public static MessageResponse from(Message message, String senderUsername) {
        return MessageResponse.builder()
                .id(message.getId())
                .roomId(message.getRoomId())
                .senderId(message.getSenderId())
                .senderUsername(senderUsername)
                .content(message.getContent())
                .createdAt(message.getCreatedAt())
                .build();
    }
}
