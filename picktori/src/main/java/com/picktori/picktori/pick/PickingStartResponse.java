package com.picktori.picktori.pick;

import com.picktori.picktori.room.RoomStatus;

import java.util.List;

public record PickingStartResponse(Long roomId, RoomStatus status, int participantCount, List<CourseProgress> courses) {
    public record CourseProgress(Long courseId, String decisionMethod, String status, Long selectedPlaceId) {
    }
}
