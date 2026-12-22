package com.picktori.picktori.pick;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record SubmitVotesRequest(@NotEmpty List<@NotNull @Valid VoteSelection> votes) {
    public record VoteSelection(@NotNull Long courseId, @NotEmpty List<@NotNull Long> placeIds) {
    }
}
