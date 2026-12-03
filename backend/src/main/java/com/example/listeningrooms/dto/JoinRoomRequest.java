package com.example.listeningrooms.dto;
import jakarta.validation.constraints.NotBlank;
public record JoinRoomRequest(@NotBlank String displayName) {}
