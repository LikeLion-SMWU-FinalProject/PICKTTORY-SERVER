package com.picktori.picktori.room;

import com.picktori.picktori.auth.TokenProvider;
import com.picktori.picktori.member.Member;
import com.picktori.picktori.member.MemberRepository;
import com.picktori.picktori.member.MemberSession;
import com.picktori.picktori.member.MemberSessionRepository;
import com.picktori.picktori.room.dto.CreateRoomRequest;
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
}
