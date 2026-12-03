package com.example.listeningrooms.repository;
import com.example.listeningrooms.entity.QueueItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface QueueItemRepository extends JpaRepository<QueueItem,Long> {
 List<QueueItem> findByRoomIdOrderByPositionAsc(Long roomId);
 Optional<QueueItem> findFirstByRoomIdAndPlayedFalseOrderByPositionAsc(Long roomId);
 Optional<QueueItem> findByIdAndRoomId(Long id,Long roomId);
}
