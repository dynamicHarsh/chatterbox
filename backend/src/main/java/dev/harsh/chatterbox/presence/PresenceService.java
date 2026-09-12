package dev.harsh.chatterbox.presence;

import dev.harsh.chatterbox.room.RoomMember;
import dev.harsh.chatterbox.room.RoomMemberRepository;
import dev.harsh.chatterbox.user.User;
import dev.harsh.chatterbox.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PresenceService {

    private static final String KEY_PREFIX = "presence:user:";
    private static final Duration TTL = Duration.ofMinutes(5);

    private final StringRedisTemplate redisTemplate;
    private final RoomMemberRepository roomMemberRepository;
    private final UserService userService;

    public void setOnline(Long userId, String username) {
        redisTemplate.opsForValue().set(KEY_PREFIX + userId, username, TTL);
    }

    public void setOffline(Long userId) {
        redisTemplate.delete(KEY_PREFIX + userId);
    }

    public void heartbeat(Long userId, String username) {
        setOnline(userId, username);
    }

    public boolean isOnline(Long userId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + userId));
    }

    public List<String> getOnlineUsersInRoom(Long roomId) {
        List<RoomMember> members = roomMemberRepository.findByIdRoomId(roomId);

        return members.stream()
                .map(member -> member.getId().getUserId())
                .filter(this::isOnline)
                .map(userId -> userService.findById(userId)
                        .map(User::getUsername)
                        .orElse(null))
                .filter(username -> username != null)
                .toList();
    }
}
