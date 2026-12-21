package com.picktori.picktori.pick;

import com.picktori.picktori.room.RoomStatus;

import java.time.Instant;
import java.util.List;

public record MyVotesResponse(Long roomId, RoomStatus status, boolean submitted, Instant submittedAt, boolean canEdit,
                              List<VotingCourse> votingCourses, List<MyVote> votes) {
    public record VotingCourse(Long courseId, String name, String type, int displayOrder, List<Candidate> places) {
    }

    public record Candidate(Long placeId, String name, String dong, String recommendation, String mapUrl) {
    }

    public record MyVote(Long courseId, List<Long> placeIds) {
    }
}
