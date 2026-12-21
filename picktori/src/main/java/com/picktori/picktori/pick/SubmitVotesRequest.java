package com.picktori.picktori.pick;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record SubmitVotesRequest(@NotEmpty List<@Valid VoteSelection> votes) {
    public record VoteSelection(Long courseId, @NotEmpty List<Long> placeIds) {
    }
}
