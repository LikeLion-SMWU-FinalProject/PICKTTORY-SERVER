package com.picktori.picktori.auth;

import com.picktori.picktori.exception.ApiException;
import com.picktori.picktori.member.Member;
import com.picktori.picktori.member.MemberSession;
import com.picktori.picktori.member.MemberSessionRepository;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class MemberSessionResolver {
    private final MemberSessionRepository sessions;
    private final TokenProvider tokens;

    @Transactional(readOnly = true)
    public Member resolve(HttpServletRequest request, Long roomId) {
        if (roomId == null || roomId < 1)
            throw new ApiException(400, "INVALID_INPUT", "약속방 ID를 확인해 주세요.");
        if (request.getCookies() == null)
            throw new ApiException(401, "UNAUTHENTICATED", "인증이 필요합니다.");

        String value = null;
        String expected = "member_token_" + roomId;
        for (Cookie cookie : request.getCookies())
               if (expected.equals(cookie.getName())) value = cookie.getValue();

        if (value == null)
            throw new ApiException(401, "UNAUTHENTICATED", "인증이 필요합니다.");

        MemberSession session = sessions.findByTokenHash(
                tokens.hash(value)
        ).orElseThrow(() -> new ApiException(401, "UNAUTHENTICATED", "유효하지 않은 세션입니다."));

        if (session.getExpiresAt().isBefore(Instant.now()))
            throw new ApiException(401, "UNAUTHENTICATED", "만료된 세션입니다.");

        Member member = session.getMember();

        if (member.getRoom().getId() != roomId)
            throw new ApiException(403, "ROOM_ACCESS_DENIED", "방에 속한 세션이 아닙니다.");

        return member;
    }
}
