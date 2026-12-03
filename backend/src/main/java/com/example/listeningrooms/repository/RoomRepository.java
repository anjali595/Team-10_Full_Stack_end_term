package com.example.listeningrooms.repository;
import com.example.listeningrooms.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface RoomRepository extends JpaRepository<Room,Long> { java.util.Optional<Room> findByInviteCode(String code); }
