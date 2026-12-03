package com.example.listeningrooms.entity;
import jakarta.persistence.*; import java.time.Instant;
@Entity @Table(name="skip_votes", uniqueConstraints=@UniqueConstraint(columnNames={"roomId","memberId","trackId"}))
public class Vote {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; private Long roomId; private Long memberId; private Long trackId; private Instant createdAt=Instant.now();
 public Long getId(){return id;} public Long getRoomId(){return roomId;} public void setRoomId(Long v){roomId=v;} public Long getMemberId(){return memberId;} public void setMemberId(Long v){memberId=v;} public Long getTrackId(){return trackId;} public void setTrackId(Long v){trackId=v;} public Instant getCreatedAt(){return createdAt;}
}
