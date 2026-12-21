package com.picktori.picktori.room;

import com.picktori.picktori.member.Member;

public record JoinRoomResult(Room room, Member member, String token, String entryType) {
}
