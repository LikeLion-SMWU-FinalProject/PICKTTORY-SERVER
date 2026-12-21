package com.picktori.picktori.pick;

import com.picktori.picktori.room.RoomStatus;

import java.util.List;

public record PickingStatusResponse(Long roomId, String name, RoomStatus status, String roomUrl, int participantCount,
                                    int submittedCount, List<String> unsubmittedNicknames, Me me, boolean canClose,
                                    boolean canRequestVote, List<CourseStatus> courses) {
    public record Me(boolean submitted, boolean canSubmitVote) {
    }

    public record CourseStatus(Long courseId, String name, String type, String decisionMethod, String status) {
    }
}
