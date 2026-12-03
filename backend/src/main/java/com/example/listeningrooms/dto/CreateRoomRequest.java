package com.example.listeningrooms.dto;
import jakarta.validation.constraints.NotBlank;
public record CreateRoomRequest(@NotBlank String roomName,@NotBlank String hostName) {}
