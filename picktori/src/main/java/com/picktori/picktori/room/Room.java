package com.picktori.picktori.room;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(nullable = false, length = 20)
    private String name;

    private LocalDate meetingDate;

    @Column(length = 20)
    private String region;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomStatus status;

    @Column(nullable = false, unique = true, length = 36)
    private String inviteCode;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Room() {
    }

    public Room(String name, LocalDate meetingDate, String region) {
        this.name = name;
        this.meetingDate = meetingDate;
        this.region = region;
        this.status = RoomStatus.COLLECTING;
        this.inviteCode = UUID.randomUUID().toString();
        this.createdAt = LocalDateTime.now();
    }

    public void changeName(String name) {
        this.name = name;
    }

    public void changeSchedule(LocalDate meetingDate, String region) {
        this.meetingDate = meetingDate;
        this.region = region;
    }

    public void changeStatus(RoomStatus status) {
        this.status = status;
    }

}
