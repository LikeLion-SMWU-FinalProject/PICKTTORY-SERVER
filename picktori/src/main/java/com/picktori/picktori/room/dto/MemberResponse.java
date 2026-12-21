package com.picktori.picktori.room.dto;

import com.picktori.picktori.member.Member;
import com.picktori.picktori.member.MemberRole;

public record MemberResponse(Long memberId, String nickname, MemberRole role) {
    public static MemberResponse from(Member member) {
        return new MemberResponse(member.getId(), member.getNickname(), member.getRole());
    }
}
