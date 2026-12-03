package com.example.listeningrooms.dto;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
public record AddTrackRequest(@NotBlank String title,String artist,@NotBlank String audioUrl,Integer durationSeconds,@NotNull Long memberId) {}
