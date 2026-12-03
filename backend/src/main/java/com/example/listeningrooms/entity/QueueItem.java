package com.example.listeningrooms.entity;
import jakarta.persistence.*; import java.time.Instant;
@Entity @Table(name="queue_items")
public class QueueItem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private Long roomId; @Column(nullable=false) private Long trackId;
 @Column(nullable=false) private Long addedByMemberId; private Integer position;
 private boolean played=false; private Instant addedAt=Instant.now();
 public Long getId(){return id;} public Long getRoomId(){return roomId;} public void setRoomId(Long v){roomId=v;} public Long getTrackId(){return trackId;} public void setTrackId(Long v){trackId=v;} public Long getAddedByMemberId(){return addedByMemberId;} public void setAddedByMemberId(Long v){addedByMemberId=v;} public Integer getPosition(){return position;} public void setPosition(Integer v){position=v;} public boolean isPlayed(){return played;} public void setPlayed(boolean v){played=v;} public Instant getAddedAt(){return addedAt;}
}
