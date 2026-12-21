package com.picktori.picktori.course;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Getter
public class KakaoPlace {
    @Id
    private String kakaoPlaceId;
    private String name;
    @Column(length = 500)
    private String address;
    private String dong;
    private String category;
    private double latitude;
    private double longitude;
    private String mapUrl;

    protected KakaoPlace() {
    }

    public KakaoPlace(String id, String name, String address, String dong, String category, double lat, double lon, String url) {
        this.kakaoPlaceId = id;
        this.name = name;
        this.address = address;
        this.dong = dong;
        this.category = category;
        this.latitude = lat;
        this.longitude = lon;
        this.mapUrl = url;
    }
}
