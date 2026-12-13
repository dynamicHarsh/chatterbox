package dev.harsh.chatterbox.message;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.harsh.chatterbox.message.dto.MessageResponse;
import dev.harsh.chatterbox.message.dto.SendMessageRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import dev.harsh.chatterbox.user.User;
import dev.harsh.chatterbox.user.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    public MessageResponse sendMessage(Long senderId, String senderUsername, SendMessageRequest request) {
        Message message = Message.builder()
                .roomId(request.getRoomId())
                .senderId(senderId)
                .content(request.getContent())
                .build();
        message = messageRepository.save(message);

        MessageResponse response = MessageResponse.from(message, senderUsername);

        // Publish to Redis channel for cross-instance broadcasting
        try {
            String json = objectMapper.writeValueAsString(response);
            String channel = "chat:room:" + request.getRoomId();
            redisTemplate.convertAndSend(channel, json);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize message for Redis publish", e);
        }

        return response;
    }

    public CursorPage getMessages(Long roomId, LocalDateTime cursor, int size) {
        List<Message> messages;

        if (cursor == null) {
            messages = messageRepository.findByRoomIdOrderByCreatedAtDesc(roomId, PageRequest.of(0, size));
        } else {
            messages = messageRepository.findByRoomIdAndCreatedAtBefore(roomId, cursor, PageRequest.of(0, size));
        }

        List<Long> senderIds = messages.stream().map(Message::getSenderId).distinct().toList();
        Map<Long, String> usernameMap = userRepository.findAllById(senderIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername));

        List<MessageResponse> responseList = messages.stream()
                .map(m -> MessageResponse.from(m, usernameMap.get(m.getSenderId())))
                .toList();

        LocalDateTime nextCursor = null;
        if (messages.size() == size && !messages.isEmpty()) {
            nextCursor = messages.get(messages.size() - 1).getCreatedAt();
        }

        return new CursorPage(responseList, nextCursor);
    }

    public List<MessageResponse> searchMessages(Long roomId, String query, int limit) {
        List<Message> messages = messageRepository.searchInRoom(roomId, query, limit);

        List<Long> senderIds = messages.stream().map(Message::getSenderId).distinct().toList();
        Map<Long, String> usernameMap = userRepository.findAllById(senderIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername));

        return messages.stream()
                .map(m -> MessageResponse.from(m, usernameMap.get(m.getSenderId())))
                .toList();
    }

    public List<MessageResponse> getMessageContext(Long roomId, Long messageId, int around) {
        List<Message> messages = messageRepository.findContextAround(roomId, messageId, around);
        messages.sort((a, b) -> a.getId().compareTo(b.getId()));

        List<Long> senderIds = messages.stream().map(Message::getSenderId).distinct().toList();
        Map<Long, String> usernameMap = userRepository.findAllById(senderIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername));

        return messages.stream()
                .map(m -> MessageResponse.from(m, usernameMap.get(m.getSenderId())))
                .toList();
    }

    public record CursorPage(List<MessageResponse> messages, LocalDateTime nextCursor) {}
}
