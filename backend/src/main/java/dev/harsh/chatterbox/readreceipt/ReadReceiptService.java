package dev.harsh.chatterbox.readreceipt;

import dev.harsh.chatterbox.exception.ResourceNotFoundException;
import dev.harsh.chatterbox.message.MessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReadReceiptService {

    private final ReadReceiptRepository readReceiptRepository;
    private final MessageRepository messageRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional
    public void markRead(Long userId, Long roomId, Long messageId) {
        messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message not found: " + messageId));

        ReadReceipt receipt = readReceiptRepository.findByUserIdAndRoomId(userId, roomId)
                .orElse(ReadReceipt.builder().userId(userId).roomId(roomId).build());

        if (receipt.getLastReadMessageId() == null || messageId > receipt.getLastReadMessageId()) {
            receipt.setLastReadMessageId(messageId);
            readReceiptRepository.save(receipt);

            messagingTemplate.convertAndSend(
                    "/topic/room." + roomId + ".read",
                    Map.of("userId", userId, "lastReadMessageId", messageId)
            );
        }
    }

    public Map<String, Long> getReceiptsForRoom(Long roomId) {
        return readReceiptRepository.findByRoomId(roomId).stream()
                .collect(Collectors.toMap(
                        r -> r.getUserId().toString(),
                        ReadReceipt::getLastReadMessageId
                ));
    }

    public Long getLastReadMessageId(Long userId, Long roomId) {
        return readReceiptRepository.findByUserIdAndRoomId(userId, roomId)
                .map(ReadReceipt::getLastReadMessageId)
                .orElse(null);
    }
}
