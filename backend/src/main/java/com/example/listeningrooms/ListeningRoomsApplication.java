package com.example.listeningrooms;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
@SpringBootApplication
@org.springframework.scheduling.annotation.EnableScheduling
public class ListeningRoomsApplication {
  public static void main(String[] args) { SpringApplication.run(ListeningRoomsApplication.class, args); }
}
