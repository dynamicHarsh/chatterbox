package dev.harsh.chatterbox.room;

import dev.harsh.chatterbox.room.dto.CreateRoomRequest;
import dev.harsh.chatterbox.room.dto.RoomResponse;
import dev.harsh.chatterbox.user.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    @PostMapping
    public ResponseEntity<RoomResponse> createRoom(@Valid @RequestBody CreateRoomRequest request) {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        RoomResponse response = roomService.createRoom(request, user.getId());
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<RoomResponse>> getRooms() {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        List<RoomResponse> rooms = roomService.getRoomsForUser(user.getId());
        return ResponseEntity.ok(rooms);
    }

    @GetMapping("/discover")
    public ResponseEntity<List<RoomResponse>> discoverRooms() {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        List<RoomResponse> rooms = roomService.getRoomsNotJoinedByUser(user.getId());
        return ResponseEntity.ok(rooms);
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoomResponse> getRoom(@PathVariable Long id) {
        Room room = roomService.getRoom(id);
        int memberCount = roomService.getMemberCount(id);
        return ResponseEntity.ok(RoomResponse.from(room, memberCount));
    }

    @PostMapping("/{id}/join")
    public ResponseEntity<RoomResponse> joinRoom(@PathVariable Long id) {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        roomService.addMember(id, user.getId());
        Room room = roomService.getRoom(id);
        int memberCount = roomService.getMemberCount(id);
        return ResponseEntity.ok(RoomResponse.from(room, memberCount));
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<Void> addMember(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        Long userId = body.get("userId");
        roomService.addMember(id, userId);
        return ResponseEntity.ok().build();
    }
}
