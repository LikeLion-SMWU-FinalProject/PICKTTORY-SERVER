package com.picktori.picktori.result;

import com.picktori.picktori.room.RoomStatus;

import java.time.LocalDate;
import java.util.List;

public record ParticipantResultResponse(Long roomId, String name, LocalDate meetingDate, String region,
                                        RoomStatus status, int memberCount, List<Avatar> memberAvatars, Me me,
                                        List<Course> courses) {
    public record Avatar(String initial) {
    }

    public record Me(Long memberId, String nickname, String role) {
    }

    public record Course(Long courseId, String name, String type, int displayOrder, Place selectedPlace) {
    }

    public record Place(Long placeId, String name, String address, String dong, String category, double latitude,
                        double longitude, String mapUrl) {
    }
}
