package com.example.listeningrooms.entity;
import jakarta.persistence.*; import java.time.Instant;
@Entity @Table(name="playback_states")
public class PlaybackState {
 @Id private Long roomId; private Long trackId; @Enumerated(EnumType.STRING) private PlaybackStatus status=PlaybackStatus.PAUSED;
 private double positionSeconds=0; private Instant updatedAt=Instant.now(); private long sequenceNumber=0;
 public Long getRoomId(){return roomId;} public void setRoomId(Long v){roomId=v;} public Long getTrackId(){return trackId;} public void setTrackId(Long v){trackId=v;} public PlaybackStatus getStatus(){return status;} public void setStatus(PlaybackStatus v){status=v;} public double getPositionSeconds(){return positionSeconds;} public void setPositionSeconds(double v){positionSeconds=v;} public Instant getUpdatedAt(){return updatedAt;} public void setUpdatedAt(Instant v){updatedAt=v;} public long getSequenceNumber(){return sequenceNumber;} public void setSequenceNumber(long v){sequenceNumber=v;}
}
