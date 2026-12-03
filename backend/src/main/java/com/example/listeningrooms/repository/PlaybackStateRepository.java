package com.example.listeningrooms.repository;
import com.example.listeningrooms.entity.PlaybackState;
import com.example.listeningrooms.entity.PlaybackStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface PlaybackStateRepository extends JpaRepository<PlaybackState,Long> { List<PlaybackState> findByStatus(PlaybackStatus status); }
