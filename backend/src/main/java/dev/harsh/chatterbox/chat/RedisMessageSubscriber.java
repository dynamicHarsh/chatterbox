package dev.harsh.chatterbox.chat;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.harsh.chatterbox.message.dto.MessageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisMessageSubscriber {

    private final RedisMessageListenerContainer listenerContainer;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;

    private final Map<String, MessageListener> activeSubscriptions = new ConcurrentHashMap<>();

    /**
     * Subscribe to a Redis channel for a specific room.
     * Idempotent — if already subscribed, does nothing.
     */
    public void subscribeToRoom(Long roomId) {
        String channel = "chat:room:" + roomId;

        activeSubscriptions.computeIfAbsent(channel, ch -> {
            MessageListener listener = (message, pattern) -> {
                try {
                    String json = new String(message.getBody());
                    MessageResponse response = objectMapper.readValue(json, MessageResponse.class);

                    String destination = "/topic/room." + roomId;
                    messagingTemplate.convertAndSend(destination, response);
                    log.debug("Broadcast message to {}", destination);
                } catch (Exception e) {
                    log.error("Failed to process Redis message on channel {}", ch, e);
                }
            };

            listenerContainer.addMessageListener(listener, new ChannelTopic(ch));
            log.info("Subscribed to Redis channel: {}", ch);
            return listener;
        });
    }

    /**
     * Unsubscribe from a Redis channel for a specific room.
     */
    public void unsubscribeFromRoom(Long roomId) {
        String channel = "chat:room:" + roomId;
        MessageListener listener = activeSubscriptions.remove(channel);

        if (listener != null) {
            listenerContainer.removeMessageListener(listener, new ChannelTopic(channel));
            log.info("Unsubscribed from Redis channel: {}", channel);
        }
    }
}
