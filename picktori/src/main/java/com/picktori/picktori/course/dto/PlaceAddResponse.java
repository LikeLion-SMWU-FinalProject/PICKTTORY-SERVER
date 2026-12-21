package com.picktori.picktori.course.dto;

import com.picktori.picktori.course.Place;

public record PlaceAddResponse(Long placeId, Long courseId, String kakaoPlaceId, String name, String address,
                               String dong, String category, double latitude, double longitude, String mapUrl,
                               String recommendation, Author author) {

    public record Author(Long memberId, String nickname) {
    }

    public static PlaceAddResponse of(Place p) {
        return new PlaceAddResponse(
                p.getId(),
                p.getCourse().getId(),
                p.getKakaoPlaceId(),
                p.getName(),
                p.getAddress(),
                p.getDong(),
                p.getCategory(),
                p.getLatitude(),
                p.getLongitude(),
                p.getMapUrl(),
                p.getRecommendation(),
                p.getAuthor() == null ? null : new Author(p.getAuthor().getId(), p.getAuthor().getNickname()));
    }
}
