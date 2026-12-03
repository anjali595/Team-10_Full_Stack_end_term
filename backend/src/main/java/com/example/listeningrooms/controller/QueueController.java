package com.example.listeningrooms.controller;
import com.example.listeningrooms.dto.AddTrackRequest;import com.example.listeningrooms.service.QueueService;import com.example.listeningrooms.service.PlaybackService;import org.springframework.web.bind.annotation.*;import jakarta.validation.Valid;import java.util.*;
@RestController @RequestMapping("/api/rooms/{roomId}/queue") public class QueueController {
 private final QueueService service;private final PlaybackService playback;public QueueController(QueueService s,PlaybackService p){service=s;playback=p;}
 @GetMapping public Object list(@PathVariable Long roomId){return service.list(roomId);}
 @PostMapping public Object add(@PathVariable Long roomId,@Valid @RequestBody AddTrackRequest r){return service.add(roomId,r.memberId(),r.title(),r.artist(),r.audioUrl(),r.durationSeconds());}
 @DeleteMapping("/{itemId}") public Object remove(@PathVariable Long roomId,@PathVariable Long itemId,@RequestParam Long memberId){service.remove(roomId,memberId,itemId);return Map.of("message","Queue item removed");}
 @PutMapping("/{itemId}/position") public Object reorder(@PathVariable Long roomId,@PathVariable Long itemId,@RequestParam Long memberId,@RequestParam int position){service.reorder(roomId,memberId,itemId,position);return Map.of("message","Queue reordered");}
 @PostMapping("/vote-skip") public Object vote(@PathVariable Long roomId,@RequestParam Long memberId){Map<String,Object> v=new LinkedHashMap<>(service.vote(roomId,memberId));if(Boolean.TRUE.equals(v.get("passed"))){playback.advanceAfterVote(roomId);v.put("advanced",true);}else v.put("advanced",false);return v;}
}
