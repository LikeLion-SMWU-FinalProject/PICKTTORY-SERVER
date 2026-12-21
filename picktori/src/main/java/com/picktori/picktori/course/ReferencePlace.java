package com.picktori.picktori.course;

import com.picktori.picktori.room.Room;
import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Getter
public class ReferencePlace {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(optional = false)
    @JoinColumn(name = "room_id", unique = true)
    private Room room;
    @Column(nullable = false)
    private String kakaoPlaceId;
    private String name;
    private double latitude;
    private double longitude;

    protected ReferencePlace() {
    }

    public ReferencePlace(Room room, String id) {
        this.room = room;
        this.kakaoPlaceId = id;
        this.name = id;
    }

    public ReferencePlace(Room room, KakaoPlace source) {
        this.room = room;
        update(source);
    }

    public void update(String id) {
        this.kakaoPlaceId = id;
        this.name = id;
    }

    public void update(KakaoPlace source) {
        this.kakaoPlaceId = source.getKakaoPlaceId();
        this.name = source.getName();
        this.latitude = source.getLatitude();
        this.longitude = source.getLongitude();
    }
}
