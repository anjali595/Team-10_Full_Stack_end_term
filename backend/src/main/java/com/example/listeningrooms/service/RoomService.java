package com.example.listeningrooms.service;

import com.example.listeningrooms.entity.Member;
import com.example.listeningrooms.entity.PlaybackState;
import com.example.listeningrooms.entity.Room;
import com.example.listeningrooms.entity.RoomRole;
import com.example.listeningrooms.repository.MemberRepository;
import com.example.listeningrooms.repository.PlaybackStateRepository;
import com.example.listeningrooms.repository.RoomRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class RoomService {

    private final RoomRepository rooms;
    private final MemberRepository members;
    private final PlaybackStateRepository states;
    private final SimpMessagingTemplate broker;

    public RoomService(
            RoomRepository rooms,
            MemberRepository members,
            PlaybackStateRepository states,
            SimpMessagingTemplate broker) {
        this.rooms = rooms;
        this.members = members;
        this.states = states;
        this.broker = broker;
    }

    @Transactional
    public Map<String, Object> create(String name, String host) {
        // First save the room to obtain its generated ID.
        // hostMemberId must be nullable during this initial insert because
        // the host member itself needs the room ID.
        Room room = new Room();
        room.setName(name);
        room.setInviteCode(UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        room = rooms.save(room);

        // Create the host as a member of the newly-created room.
        Member member = new Member();
        member.setRoomId(room.getId());
        member.setDisplayName(host);
        member.setRole(RoomRole.HOST);
        member = members.save(member);

        // Now that the host has an ID, link that member to the room.
        room.setHostMemberId(member.getId());
        room = rooms.save(room);

        // Initialize the room's playback state.
        PlaybackState state = new PlaybackState();
        state.setRoomId(room.getId());
        states.save(state);

        return roomView(room, member);
    }

    @Transactional
    public Map<String, Object> join(String code, String display) {
        Room room = rooms.findByInviteCode(code.toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new NoSuchElementException("Room not found"));

        Member member = new Member();
        member.setRoomId(room.getId());
        member.setDisplayName(display);
        member.setRole(RoomRole.LISTENER);
        member = members.save(member);

        return roomView(room, member);
    }

    public Map<String, Object> roomView(Room room, Member member) {
        return Map.of(
                "roomId", room.getId(),
                "roomName", room.getName(),
                "inviteCode", room.getInviteCode(),
                "memberId", member.getId(),
                "displayName", member.getDisplayName(),
                "role", member.getRole()
        );
    }

    public Room requireRoom(Long id) {
        return rooms.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Room not found"));
    }

    public Member requireMember(Long roomId, Long memberId) {
        return members.findByIdAndRoomId(memberId, roomId)
                .orElseThrow(() -> new NoSuchElementException("Member not found in room"));
    }

    public List<Map<String, Object>> members(Long roomId) {
        requireRoom(roomId);
        return members.findByRoomId(roomId).stream()
                .map(member -> Map.<String, Object>of(
                        "memberId", member.getId(),
                        "displayName", member.getDisplayName(),
                        "role", member.getRole(),
                        "online", member.isOnline(),
                        "joinedAt", member.getJoinedAt().toString()
                ))
                .toList();
    }

    @Transactional
    public void handover(Long roomId, Long hostId, Long newHostId) {
        Room room = requireRoom(roomId);
        Member oldHost = requireMember(roomId, hostId);
        Member newHost = requireMember(roomId, newHostId);

        if (oldHost.getRole() != RoomRole.HOST) {
            throw new IllegalStateException("Only host can hand over");
        }
        if (oldHost.getId().equals(newHost.getId())) {
            throw new IllegalArgumentException("Choose another member");
        }

        oldHost.setRole(RoomRole.LISTENER);
        newHost.setRole(RoomRole.HOST);
        room.setHostMemberId(newHost.getId());

        rooms.save(room);
        members.save(oldHost);
        members.save(newHost);
        broker.convertAndSend("/topic/rooms/" + roomId + "/members", members(roomId));
    }

    @Transactional
    public void changeRole(Long roomId, Long actorId, Long targetId, String role) {
        Member actor = requireMember(roomId, actorId);
        Member target = requireMember(roomId, targetId);

        if (actor.getRole() != RoomRole.HOST && actor.getRole() != RoomRole.ADMIN) {
            throw new IllegalStateException("Only Host/Admin can change roles");
        }

        RoomRole nextRole = RoomRole.valueOf(role.toUpperCase(Locale.ROOT));
        if (nextRole == RoomRole.HOST) {
            throw new IllegalArgumentException("Use host handover to assign Host");
        }
        if (target.getRole() == RoomRole.HOST) {
            throw new IllegalStateException("Host role cannot be changed here");
        }

        target.setRole(nextRole);
        members.save(target);
        broker.convertAndSend("/topic/rooms/" + roomId + "/members", members(roomId));
    }

    @Transactional
    public void removeMember(Long roomId, Long actorId, Long targetId) {
        Member actor = requireMember(roomId, actorId);
        Member target = requireMember(roomId, targetId);

        if (actor.getRole() != RoomRole.HOST && actor.getRole() != RoomRole.ADMIN) {
            throw new IllegalStateException("Only Host/Admin can remove members");
        }
        if (target.getRole() == RoomRole.HOST) {
            throw new IllegalStateException("Host cannot be removed; hand over first");
        }

        members.delete(target);
        broker.convertAndSend("/topic/rooms/" + roomId + "/members", members(roomId));
    }

    @Transactional
    public void presence(Long roomId, Long memberId, boolean online) {
        Member member = requireMember(roomId, memberId);
        member.setOnline(online);
        members.save(member);
        broker.convertAndSend("/topic/rooms/" + roomId + "/members", members(roomId));
    }
}
