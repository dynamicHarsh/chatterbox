package dev.harsh.chatterbox.readreceipt;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReadReceiptRepository extends JpaRepository<ReadReceipt, ReadReceiptId> {

    Optional<ReadReceipt> findByUserIdAndRoomId(Long userId, Long roomId);

    List<ReadReceipt> findByRoomId(Long roomId);
}
