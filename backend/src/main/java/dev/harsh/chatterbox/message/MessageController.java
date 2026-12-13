package dev.harsh.chatterbox.message;

import dev.harsh.chatterbox.chat.RedisMessageSubscriber;
import dev.harsh.chatterbox.message.dto.MessageResponse;
import dev.harsh.chatterbox.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/rooms/{roomId}/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;
    private final RedisMessageSubscriber redisMessageSubscriber;

    @GetMapping
    public ResponseEntity<MessageService.CursorPage> getMessages(
            @PathVariable Long roomId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime cursor,
            @RequestParam(defaultValue = "50") int size) {

        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        redisMessageSubscriber.subscribeToRoom(roomId);
        MessageService.CursorPage page = messageService.getMessages(roomId, cursor, size);
        return ResponseEntity.ok(page);
    }

    @GetMapping("/context")
    public ResponseEntity<List<MessageResponse>> getMessageContext(
            @PathVariable Long roomId,
            @RequestParam Long messageId,
            @RequestParam(defaultValue = "25") int around) {

        List<MessageResponse> results = messageService.getMessageContext(roomId, messageId, Math.min(around, 50));
        return ResponseEntity.ok(results);
    }

    @GetMapping("/search")
    public ResponseEntity<List<MessageResponse>> searchMessages(
            @PathVariable Long roomId,
            @RequestParam String q,
            @RequestParam(defaultValue = "20") int limit) {

        List<MessageResponse> results = messageService.searchMessages(roomId, q, Math.min(limit, 50));
        return ResponseEntity.ok(results);
    }
}
