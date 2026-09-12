package dev.harsh.chatterbox.readreceipt;

import dev.harsh.chatterbox.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/rooms/{roomId}")
@RequiredArgsConstructor
public class ReadReceiptController {

    private final ReadReceiptService readReceiptService;

    @PostMapping("/read")
    public ResponseEntity<Void> markRead(
            @PathVariable Long roomId,
            @RequestBody Map<String, Long> body) {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Long messageId = body.get("messageId");
        readReceiptService.markRead(user.getId(), roomId, messageId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/read-receipts")
    public ResponseEntity<Map<String, Long>> getReceipts(@PathVariable Long roomId) {
        Map<String, Long> receipts = readReceiptService.getReceiptsForRoom(roomId);
        return ResponseEntity.ok(receipts);
    }
}
