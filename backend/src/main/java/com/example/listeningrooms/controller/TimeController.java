package com.example.listeningrooms.controller;
import org.springframework.web.bind.annotation.*;import java.util.Map;
@RestController @RequestMapping("/api/time") public class TimeController {@GetMapping public Map<String,Long> time(){return Map.of("serverTime",System.currentTimeMillis());}}
