package com.example.listeningrooms.service;
import com.example.listeningrooms.entity.*;import com.example.listeningrooms.repository.*;import org.springframework.messaging.simp.SimpMessagingTemplate;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;import java.time.Instant;import java.util.*;
@Service public class PlaybackService {
 private final PlaybackStateRepository states;private final RoomService rooms;private final QueueService queue;private final SimpMessagingTemplate broker;
 public PlaybackService(PlaybackStateRepository s,RoomService r,QueueService q,SimpMessagingTemplate b){states=s;rooms=r;queue=q;broker=b;}
 public PlaybackState get(Long roomId){rooms.requireRoom(roomId);return states.findById(roomId).orElseThrow();}
 @Transactional public PlaybackState command(Long roomId,Long memberId,String action,Double position,Long trackId){Member m=rooms.requireMember(roomId,memberId);if(m.getRole()!=RoomRole.HOST&&m.getRole()!=RoomRole.DJ)throw new IllegalStateException("Only Host or DJ can control playback");PlaybackState s=states.findById(roomId).orElseThrow();String a=action.toUpperCase(Locale.ROOT);switch(a){case "PLAY" -> {if(trackId!=null)s.setTrackId(trackId);if(s.getTrackId()==null){QueueItem next=queue.next(roomId);if(next==null)throw new IllegalStateException("Queue is empty");s.setTrackId(next.getTrackId());queue.markPlayed(next);}s.setStatus(PlaybackStatus.PLAYING);}case "PAUSE" -> s.setStatus(PlaybackStatus.PAUSED);case "SEEK" -> {if(position==null||position<0)throw new IllegalArgumentException("Position must be non-negative");s.setPositionSeconds(position);}case "NEXT" -> {QueueItem next=queue.next(roomId);if(next==null){s.setStatus(PlaybackStatus.PAUSED);s.setTrackId(null);s.setPositionSeconds(0);}else{s.setTrackId(next.getTrackId());queue.markPlayed(next);s.setPositionSeconds(0);s.setStatus(PlaybackStatus.PLAYING);}}default -> throw new IllegalArgumentException("Unknown action: "+action);}
 s.setUpdatedAt(Instant.now());s.setSequenceNumber(s.getSequenceNumber()+1);states.save(s);broker.convertAndSend("/topic/rooms/"+roomId, snapshot(s));return s;}
 @Transactional public PlaybackState advanceAfterVote(Long roomId){PlaybackState s=states.findById(roomId).orElseThrow();QueueItem next=queue.next(roomId);if(next==null){s.setStatus(PlaybackStatus.PAUSED);s.setTrackId(null);s.setPositionSeconds(0);}else{s.setTrackId(next.getTrackId());queue.markPlayed(next);s.setPositionSeconds(0);s.setStatus(PlaybackStatus.PLAYING);}s.setUpdatedAt(Instant.now());s.setSequenceNumber(s.getSequenceNumber()+1);states.save(s);broker.convertAndSend("/topic/rooms/"+roomId,snapshot(s));return s;}
 // Server-side fallback: advance a track even if the host browser closes after playback began.
 @org.springframework.scheduling.annotation.Scheduled(fixedDelay=1000)
 @Transactional
 public void advanceFinishedTracks(){
  for(PlaybackState state: states.findByStatus(PlaybackStatus.PLAYING)){
   if(state.getTrackId()==null) continue;
   Track track; try { track=queue.track(state.getTrackId()); } catch(RuntimeException ex) { continue; }
   Integer duration=track.getDurationSeconds();
   if(duration!=null && duration>0 && state.getPositionSeconds() + Math.max(0,(Instant.now().toEpochMilli()-state.getUpdatedAt().toEpochMilli())/1000.0) >= duration){
    advanceAfterVote(state.getRoomId());
   }
  }
 }
 public Map<String,Object> snapshot(PlaybackState s){double pos=s.getPositionSeconds();if(s.getStatus()==PlaybackStatus.PLAYING)pos+=Math.max(0,(Instant.now().toEpochMilli()-s.getUpdatedAt().toEpochMilli())/1000.0);Map<String,Object> m=new LinkedHashMap<>();m.put("roomId",s.getRoomId());m.put("trackId",s.getTrackId());m.put("status",s.getStatus());m.put("positionSeconds",pos);m.put("serverTimestamp",Instant.now().toEpochMilli());m.put("sequenceNumber",s.getSequenceNumber());return m;}
}
