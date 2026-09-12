package dev.harsh.chatterbox.chat;

import dev.harsh.chatterbox.presence.PresenceService;
import dev.harsh.chatterbox.room.RoomMemberRepository;
import dev.harsh.chatterbox.user.User;
import dev.harsh.chatterbox.user.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketSessionManager {

    private final PresenceService presenceService;
    private final UserService userService;
    private final RoomMemberRepository roomMemberRepository;
    private final SimpMessagingTemplate messagingTemplate;

    // sessionId -> username
    private final Map<String, String> sessionUserMap = new ConcurrentHashMap<>();

    // username -> set of sessionIds
    private final Map<String, Set<String>> userSessionsMap = new ConcurrentHashMap<>();

    @EventListener
    public void handleSessionConnect(SessionConnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        Principal user = accessor.getUser();
        String sessionId = accessor.getSessionId();

        if (user != null && sessionId != null) {
            String username = user.getName();
            sessionUserMap.put(sessionId, username);
            userSessionsMap.computeIfAbsent(username, k -> ConcurrentHashMap.newKeySet()).add(sessionId);
            userService.findByUsername(username).ifPresent(u -> {
                presenceService.setOnline(u.getId(), username);
                broadcastPresence(u.getId(), username, "ONLINE");
            });
            log.info("WebSocket session connected: {} (user: {})", sessionId, username);
        }
    }

    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();

        if (sessionId != null) {
            String username = sessionUserMap.remove(sessionId);
            if (username != null) {
                Set<String> sessions = userSessionsMap.get(username);
                if (sessions != null) {
                    sessions.remove(sessionId);
                    if (sessions.isEmpty()) {
                        userSessionsMap.remove(username);
                        userService.findByUsername(username).ifPresent(u -> {
                            presenceService.setOffline(u.getId());
                            broadcastPresence(u.getId(), username, "OFFLINE");
                        });
                    }
                }
                log.info("WebSocket session disconnected: {} (user: {})", sessionId, username);
            }
        }
    }

    public boolean isUserOnline(String username) {
        Set<String> sessions = userSessionsMap.get(username);
        return sessions != null && !sessions.isEmpty();
    }

    public Set<String> getOnlineUsers() {
        return userSessionsMap.keySet();
    }

    private void broadcastPresence(Long userId, String username, String status) {
        Map<String, String> payload = Map.of("username", username, "status", status);
        roomMemberRepository.findByIdUserId(userId).forEach(member -> {
            String dest = "/topic/room." + member.getId().getRoomId() + ".presence";
            messagingTemplate.convertAndSend(dest, payload);
        });
    }
}
