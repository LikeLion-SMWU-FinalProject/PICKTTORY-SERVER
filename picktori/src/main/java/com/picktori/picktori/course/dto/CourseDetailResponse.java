package com.picktori.picktori.course.dto;

import com.picktori.picktori.course.*;
import com.picktori.picktori.room.RoomStatus;

import java.util.*;

public record CourseDetailResponse(Long roomId, RoomStatus status, Long courseId, String name, CourseType type,
                                   long placeCount, int maxPlaces, ReferencePlace referencePlace,
                                   boolean canModifyReferencePlace, boolean canAddPlace, List<PlaceDetail> places) {

    public record ReferencePlace(String kakaoPlaceId,
            String name, double latitude, double longitude) {
    }

    public record PlaceDetail(Long placeId, String kakaoPlaceId, int displayNumber, String name, String address,
                              String dong, String category, double latitude, double longitude, String mapUrl,
                              Double distanceMeters, String recommendation, Author author,
                              boolean canEditRecommendation, boolean canDelete) {
    }

    public record Author(Long memberId, String initial) {
    }
}
