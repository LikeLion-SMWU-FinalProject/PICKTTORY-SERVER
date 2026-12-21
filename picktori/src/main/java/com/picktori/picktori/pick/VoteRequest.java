package com.picktori.picktori.pick;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record VoteRequest(@NotEmpty List<Long> placeIds) {
}
