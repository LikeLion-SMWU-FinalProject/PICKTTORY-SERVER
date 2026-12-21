package com.picktori.picktori.result;

import com.picktori.picktori.room.RoomStatus;

import java.util.List;

public record PickingResultsResponse(Long roomId, String name, RoomStatus status, int participantCount,
                                     int submittedCount, List<CourseResult> courses) {
    public record CourseResult(Long courseId, String name, String type, int displayOrder, String decisionMethod,
                               String confirmationReason, Long selectedPlaceId, List<Long> rouletteCandidatePlaceIds,
                               List<PlaceResult> places) {
    }

    public record PlaceResult(Long placeId, String name, Long voteCount) {
    }
}
