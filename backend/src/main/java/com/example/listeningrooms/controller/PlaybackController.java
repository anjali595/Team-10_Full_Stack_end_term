package com.example.listeningrooms.controller;
import com.example.listeningrooms.dto.PlaybackRequest;import com.example.listeningrooms.service.PlaybackService;import org.springframework.web.bind.annotation.*;import jakarta.validation.Valid;import java.util.*;
@RestController @RequestMapping("/api/rooms/{roomId}/playback") public class PlaybackController {
 private final PlaybackService service;public PlaybackController(PlaybackService s){service=s;}
 @GetMapping public Object state(@PathVariable Long roomId){return service.snapshot(service.get(roomId));}
 @PostMapping public Object command(@PathVariable Long roomId,@Valid @RequestBody PlaybackRequest r){if(r.memberId()==null)throw new IllegalArgumentException("memberId is required");return service.snapshot(service.command(roomId,r.memberId(),r.action(),r.positionSeconds(),r.trackId()));}
}
