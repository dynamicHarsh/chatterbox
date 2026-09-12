package dev.harsh.chatterbox.room;

import dev.harsh.chatterbox.exception.DuplicateResourceException;
import dev.harsh.chatterbox.exception.ResourceNotFoundException;
import dev.harsh.chatterbox.room.dto.CreateRoomRequest;
import dev.harsh.chatterbox.room.dto.RoomResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;
    private final RoomMemberRepository roomMemberRepository;

    @Transactional
    public RoomResponse createRoom(CreateRoomRequest request, Long creatorId) {
        Room room = Room.builder()
                .name(request.getName())
                .type(request.getType())
                .createdBy(creatorId)
                .build();
        room = roomRepository.save(room);

        // Add creator as member
        addMemberInternal(room.getId(), creatorId);

        // Add all requested members
        int memberCount = 1;
        if (request.getMemberIds() != null) {
            for (Long memberId : request.getMemberIds()) {
                if (!memberId.equals(creatorId)) {
                    addMemberInternal(room.getId(), memberId);
                    memberCount++;
                }
            }
        }

        return RoomResponse.from(room, memberCount);
    }

    public List<RoomResponse> getRoomsForUser(Long userId) {
        List<Room> rooms = roomRepository.findRoomsByUserId(userId);
        return rooms.stream()
                .map(room -> {
                    int memberCount = roomMemberRepository.findByIdRoomId(room.getId()).size();
                    return RoomResponse.from(room, memberCount);
                })
                .toList();
    }

    public List<RoomResponse> getRoomsNotJoinedByUser(Long userId) {
        List<Room> rooms = roomRepository.findRoomsNotJoinedByUser(userId);
        return rooms.stream()
                .map(room -> {
                    int memberCount = roomMemberRepository.findByIdRoomId(room.getId()).size();
                    return RoomResponse.from(room, memberCount);
                })
                .toList();
    }

    @Transactional
    public void addMember(Long roomId, Long userId) {
        roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found: " + roomId));

        if (roomMemberRepository.existsByIdRoomIdAndIdUserId(roomId, userId)) {
            throw new DuplicateResourceException("User is already a member of this room");
        }

        addMemberInternal(roomId, userId);
    }

    public Room getRoom(Long roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found: " + roomId));
    }

    public boolean isMember(Long roomId, Long userId) {
        return roomMemberRepository.existsByIdRoomIdAndIdUserId(roomId, userId);
    }

    public int getMemberCount(Long roomId) {
        return roomMemberRepository.findByIdRoomId(roomId).size();
    }

    private void addMemberInternal(Long roomId, Long userId) {
        RoomMember member = RoomMember.builder()
                .id(new RoomMemberId(roomId, userId))
                .build();
        roomMemberRepository.save(member);
    }
}
