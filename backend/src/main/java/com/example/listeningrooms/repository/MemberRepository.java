package com.example.listeningrooms.repository;
import com.example.listeningrooms.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MemberRepository extends JpaRepository<Member,Long> {
 List<Member> findByRoomId(Long roomId);
 java.util.Optional<Member> findByIdAndRoomId(Long id,Long roomId);
 long countByRoomIdAndOnlineTrue(Long roomId);
}
