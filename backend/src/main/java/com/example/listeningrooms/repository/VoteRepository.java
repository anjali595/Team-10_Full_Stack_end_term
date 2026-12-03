package com.example.listeningrooms.repository;
import com.example.listeningrooms.entity.Vote;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface VoteRepository extends JpaRepository<Vote,Long> { List<Vote> findByRoomIdAndTrackId(Long roomId,Long trackId); boolean existsByRoomIdAndMemberIdAndTrackId(Long roomId,Long memberId,Long trackId); void deleteByRoomIdAndTrackId(Long roomId,Long trackId); }
