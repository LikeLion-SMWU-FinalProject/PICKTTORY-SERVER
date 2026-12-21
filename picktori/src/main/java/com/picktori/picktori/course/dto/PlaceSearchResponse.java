package com.picktori.picktori.course.dto;

import java.util.List;

public record PlaceSearchResponse(List<Result> places, int page, boolean hasNext) {
    public record Result(String kakaoPlaceId, String name, String address, String dong, String category,
                         double latitude, double longitude, String mapUrl, boolean alreadyAdded) {
    }
}
