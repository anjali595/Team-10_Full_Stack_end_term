package com.example.listeningrooms.repository;
import com.example.listeningrooms.entity.Track;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface TrackRepository extends JpaRepository<Track,Long> {}
