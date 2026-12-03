package com.example.listeningrooms.entity;
import jakarta.persistence.*;
@Entity @Table(name="tracks")
public class Track {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String title; private String artist;
 @Column(nullable=false,length=1000) private String audioUrl;
 private Integer durationSeconds;
 public Long getId(){return id;} public String getTitle(){return title;} public void setTitle(String v){title=v;} public String getArtist(){return artist;} public void setArtist(String v){artist=v;} public String getAudioUrl(){return audioUrl;} public void setAudioUrl(String v){audioUrl=v;} public Integer getDurationSeconds(){return durationSeconds;} public void setDurationSeconds(Integer v){durationSeconds=v;}
}
