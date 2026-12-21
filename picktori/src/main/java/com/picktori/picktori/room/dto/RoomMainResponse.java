package com.picktori.picktori.room.dto;

import com.picktori.picktori.room.RoomStatus;

import java.time.LocalDate;
import java.util.List;

public record RoomMainResponse(Long roomId, String name, LocalDate meetingDate, String region, RoomStatus status,
                               long memberCount, int maxMembers, List<Avatar> memberAvatars, Me me, String inviteUrl,
                               boolean canInvite, boolean canAddCourse, boolean canManageCourses,
                               List<CourseSummary> courses, boolean canStartPicking,
                               String startPickingRestrictionReason, boolean allCoursesHaveSinglePlace) {
    public record Avatar(String initial) {
    }

    public record Me(Long memberId, String nickname, String role) {
    }

    public record CourseSummary(Long courseId, String name, String type, int displayOrder, long placeCount) {
    }
}
