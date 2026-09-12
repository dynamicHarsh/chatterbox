package dev.harsh.chatterbox.message;

import dev.harsh.chatterbox.chat.RedisMessageSubscriber;
import dev.harsh.chatterbox.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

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
}
