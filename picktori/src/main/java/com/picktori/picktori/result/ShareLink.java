package com.picktori.picktori.result;

import com.picktori.picktori.room.Room;
import jakarta.persistence.*;
import lombok.Getter;

import java.util.UUID;

@Entity
@Getter
public class ShareLink {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(optional = false)
    @JoinColumn(name = "room_id", unique = true)
    private Room room;
    @Column(nullable = false, unique = true)
    private String code;

    protected ShareLink() {
    }

    public ShareLink(Room room) {
        this.room = room;
        this.code = UUID.randomUUID().toString();
    }
}
