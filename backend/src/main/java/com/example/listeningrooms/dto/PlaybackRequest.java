package com.example.listeningrooms.dto;
import jakarta.validation.constraints.NotNull;
public record PlaybackRequest(@NotNull String action,Double positionSeconds,Long trackId,Long memberId) {}
