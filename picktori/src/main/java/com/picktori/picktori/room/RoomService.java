package com.picktori.picktori.room;

import com.picktori.picktori.auth.TokenProvider;
import com.picktori.picktori.member.Member;
import com.picktori.picktori.member.MemberRepository;
import com.picktori.picktori.member.MemberSession;
import com.picktori.picktori.member.MemberSessionRepository;
import com.picktori.picktori.room.dto.CreateRoomRequest;
import com.picktori.picktori.room.dto.JoinRoomRequest;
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
                .orElseThrow(() -> new IllegalArgumentException("약속방을 찾을 수 없습니다."));
        if (memberRepository.existsByRoomIdAndNickname(room.getId(), request.nickname()))
            throw new IllegalArgumentException("이미 사용 중인 닉네임입니다.");
        Member member = memberRepository.save(Member.createMember(room, request.nickname(),
                passwordEncoder.encode(request.password())));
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
                .orElseThrow(() -> new IllegalArgumentException("약속방을 찾을 수 없습니다."));
    }
}
