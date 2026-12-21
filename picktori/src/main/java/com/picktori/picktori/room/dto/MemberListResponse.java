package com.picktori.picktori.room.dto;

import java.util.List;

public record MemberListResponse(Long roomId, long memberCount, int maxMembers, List<MemberResponse> members) {
}
