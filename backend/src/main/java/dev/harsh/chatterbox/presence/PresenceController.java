package dev.harsh.chatterbox.presence;

import dev.harsh.chatterbox.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rooms/{roomId}")
@RequiredArgsConstructor
public class PresenceController {

    private final PresenceService presenceService;

    @GetMapping("/online")
    public ResponseEntity<List<String>> getOnlineUsers(@PathVariable Long roomId) {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        List<String> onlineUsers = presenceService.getOnlineUsersInRoom(roomId);
        return ResponseEntity.ok(onlineUsers);
    }
}
