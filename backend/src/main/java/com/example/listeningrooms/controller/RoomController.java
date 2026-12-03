package com.example.listeningrooms.controller;
import com.example.listeningrooms.dto.*;import com.example.listeningrooms.service.RoomService;import org.springframework.web.bind.annotation.*;import jakarta.validation.Valid;import java.util.*;
@RestController @RequestMapping("/api/rooms") public class RoomController {
 private final RoomService service;public RoomController(RoomService s){service=s;}
 @PostMapping public Map<String,Object> create(@Valid @RequestBody CreateRoomRequest r){return service.create(r.roomName(),r.hostName());}
 @PostMapping("/{code}/join") public Map<String,Object> join(@PathVariable String code,@Valid @RequestBody JoinRoomRequest r){return service.join(code,r.displayName());}
 @GetMapping("/{id}/members") public Object members(@PathVariable Long id){return service.members(id);}
 @PutMapping("/{id}/members/{targetId}/role") public Object role(@PathVariable Long id,@PathVariable Long targetId,@RequestParam Long actorId,@RequestParam String role){service.changeRole(id,actorId,targetId,role);return Map.of("message","Role updated");}
 @DeleteMapping("/{id}/members/{targetId}") public Object remove(@PathVariable Long id,@PathVariable Long targetId,@RequestParam Long actorId){service.removeMember(id,actorId,targetId);return Map.of("message","Member removed");}
 @PostMapping("/{id}/members/{memberId}/presence") public Object presence(@PathVariable Long id,@PathVariable Long memberId,@RequestParam(defaultValue="true") boolean online){service.presence(id,memberId,online);return Map.of("online",online);}
 @PostMapping("/{id}/handover") public Map<String,String> handover(@PathVariable Long id,@RequestParam Long hostId,@RequestParam Long newHostId){service.handover(id,hostId,newHostId);return Map.of("message","Host handed over");}
}
