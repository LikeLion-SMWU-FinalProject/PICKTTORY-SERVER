package com.picktori.picktori.room;

import com.picktori.picktori.auth.TokenProvider;
import com.picktori.picktori.member.Member;
import com.picktori.picktori.member.MemberRepository;
import com.picktori.picktori.member.MemberSession;
import com.picktori.picktori.member.MemberSessionRepository;
import com.picktori.picktori.room.dto.CreateRoomRequest;
import com.picktori.picktori.room.dto.JoinRoomRequest;
import com.picktori.picktori.room.dto.InvitationResponse;
import com.picktori.picktori.common.exception.RoomNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class RoomService {
    private final RoomRepository roomRepository;
    private final MemberRepository memberRepository;
    private final MemberSessionRepository memberSessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenProvider tokenProvider;

    @Transactional
    public CreateRoomResult createRoom(CreateRoomRequest request) {
        Room room = roomRepository.save(
                new Room(
                        request.name(),
                        request.meetingDate(),
                        request.region()
                )
        );

        String passwordHash = passwordEncoder.encode(request.password());
        Member host = memberRepository.save(
                Member.createHost(room, request.nickname(), passwordHash)
        );

        String token = tokenProvider.generateToken();
        Instant now = Instant.now();

        memberSessionRepository.save(
                new MemberSession(
                        host,
                        tokenProvider.hash(token),
                        now,
                        now.plus(30, ChronoUnit.DAYS)
                )
        );

        return new CreateRoomResult(room, token);
    }

    @Transactional
    public CreateRoomResult joinRoom(String inviteCode, JoinRoomRequest request) {
        Room room = roomRepository.findByInviteCode(inviteCode)
                .orElseThrow(RoomNotFoundException::new);
        Member member = memberRepository.findByRoomIdAndNickname(room.getId(), request.nickname()).orElse(null);
        if (member != null) {
            if (!passwordEncoder.matches(request.password(), member.getPasswordHash())) throw new IllegalArgumentException("비밀번호가 올바르지 않습니다.");
        } else {
            long memberCount = memberRepository.countByRoomId(room.getId());
            if (room.getStatus() != RoomStatus.COLLECTING || memberCount >= 6) throw new IllegalArgumentException("현재 신규 입장이 제한된 약속방입니다.");
            member = memberRepository.save(Member.createMember(room, request.nickname(), passwordEncoder.encode(request.password())));
        }
        String token = tokenProvider.generateToken();
        Instant now = Instant.now();
        memberSessionRepository.save(new MemberSession(member, tokenProvider.hash(token), now,
                now.plus(30, ChronoUnit.DAYS)));
        return new CreateRoomResult(room, token);
    }

    @Transactional
    public Room updateRoom(Long roomId, String name, java.time.LocalDate date, String region) {
        Room room = roomRepository.findById(roomId).orElseThrow();
        if (name != null) room.changeName(name);
        room.changeSchedule(date, region);
        return room;
    }

    public java.util.List<com.picktori.picktori.member.Member> members(Long roomId) {
        return memberRepository.findAllByRoomIdOrderByIdAsc(roomId);
    }

    public Room findByInviteCode(String inviteCode) {
        return roomRepository.findByInviteCode(inviteCode)
                .orElseThrow(RoomNotFoundException::new);
    }

    public InvitationResponse invitation(String inviteCode) {
        Room room = findByInviteCode(inviteCode);
        return InvitationResponse.of(room, memberRepository.countByRoomId(room.getId()));
    }
}
