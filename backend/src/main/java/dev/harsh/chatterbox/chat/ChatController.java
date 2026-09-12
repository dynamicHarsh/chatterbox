package dev.harsh.chatterbox.chat;

import dev.harsh.chatterbox.exception.AccessDeniedException;
import dev.harsh.chatterbox.exception.ResourceNotFoundException;
import dev.harsh.chatterbox.message.MessageService;
import dev.harsh.chatterbox.message.dto.SendMessageRequest;
import dev.harsh.chatterbox.room.RoomService;
import dev.harsh.chatterbox.user.User;
import dev.harsh.chatterbox.user.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Slf4j
@Controller
@RequiredArgsConstructor
public class ChatController {

    private final MessageService messageService;
    private final UserService userService;
    private final RoomService roomService;
    private final RedisMessageSubscriber redisMessageSubscriber;

    @MessageMapping("/chat.send")
    public void sendMessage(SendMessageRequest request, Principal principal) {
        String username = principal.getName();
        User user = userService.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        if (!roomService.isMember(request.getRoomId(), user.getId())) {
            throw new AccessDeniedException("Not a member of room " + request.getRoomId());
        }

        redisMessageSubscriber.subscribeToRoom(request.getRoomId());

        log.info("STOMP message from {} to room {}", username, request.getRoomId());
        messageService.sendMessage(user.getId(), username, request);
    }
}
