package com.picktori.picktori.room;

import com.picktori.picktori.exception.ApiException;
import com.picktori.picktori.auth.TokenProvider;
import com.picktori.picktori.member.Member;
import com.picktori.picktori.member.MemberRole;
import com.picktori.picktori.member.MemberRepository;
import com.picktori.picktori.member.MemberSession;
import com.picktori.picktori.member.MemberSessionRepository;
import com.picktori.picktori.room.dto.CreateRoomRequest;
import com.picktori.picktori.room.dto.JoinRoomRequest;
import com.picktori.picktori.room.dto.InvitationResponse;
import com.picktori.picktori.exception.RoomNotFoundException;
import com.picktori.picktori.course.CourseRepository;
import com.picktori.picktori.course.PlaceRepository;
import com.picktori.picktori.room.dto.RoomMainResponse;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class RoomService {
    private final ConcurrentHashMap<String, LoginFailure> loginFailures = new ConcurrentHashMap<>();
    private final RoomRepository roomRepository;
    private final MemberRepository memberRepository;
    private final MemberSessionRepository memberSessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenProvider tokenProvider;
    private final CourseRepository courseRepository;
    private final PlaceRepository placeRepository;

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
    public JoinRoomResult joinRoom(String inviteCode, JoinRoomRequest request) {
        Room room = roomRepository.findLockedByInviteCode(inviteCode)
                .orElseThrow(RoomNotFoundException::new);
        String failureKey = room.getId() + ":" + request.nickname();
        LoginFailure failure = loginFailures.get(failureKey);
        if (failure != null && failure.lockedUntil > Instant.now().toEpochMilli())
            throw new ApiException(429, "ENTRY_LOCKED", "잠시 후 다시 시도해 주세요.");
        Member member = memberRepository.findByRoomIdAndNickname(room.getId(), request.nickname()).orElse(null);
        String entryType = member == null ? "NEW" : "REENTRY";
        if (member != null) {
            if (!passwordEncoder.matches(request.password(), member.getPasswordHash())) {
                recordFailure(failureKey);
                throw new ApiException(401, "INVALID_PASSWORD", "비밀번호가 일치하지 않습니다.");
            }
            loginFailures.remove(failureKey);
        } else {
            long memberCount = memberRepository.countByRoomId(room.getId());
            if (room.getStatus() != RoomStatus.COLLECTING || memberCount >= 6)
                throw new IllegalArgumentException("현재 신규 입장이 제한된 약속방입니다.");
            member = memberRepository.save(Member.createMember(room, request.nickname(), passwordEncoder.encode(request.password())));
        }
        String token = tokenProvider.generateToken();
        Instant now = Instant.now();
        memberSessionRepository.save(new MemberSession(member, tokenProvider.hash(token), now,
                now.plus(30, ChronoUnit.DAYS)));
        return new JoinRoomResult(room, member, token, entryType);
    }

    private void recordFailure(String key) {
        loginFailures.compute(key, (k, v) -> {
            int attempts = v == null ? 1 : v.attempts + 1;
            return new LoginFailure(attempts, attempts >= 5 ? Instant.now().plus(60, ChronoUnit.SECONDS).toEpochMilli() : 0);
        });
    }

    private record LoginFailure(int attempts, long lockedUntil) {
    }

    @Transactional
    public Room updateRoom(Long roomId, String name, java.time.LocalDate date, String region) {
        Room room = roomRepository.findById(roomId).orElseThrow();
        if (name != null) room.changeName(name);
        room.changeSchedule(date, region);
        return room;
    }

    @Transactional
    public Room updateSchedule(Long roomId, java.time.LocalDate date, String region) {
        Room room = roomRepository.findById(roomId).orElseThrow(RoomNotFoundException::new);
        room.changeSchedule(date, region);
        return room;
    }

    @Transactional
    public Room rename(Long roomId, String name) {
        Room room = roomRepository.findById(roomId).orElseThrow(RoomNotFoundException::new);
        room.changeName(name);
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

    public RoomMainResponse main(Long roomId, Member member) {
        Room room = roomRepository.findById(roomId).orElseThrow(RoomNotFoundException::new);
        var members = memberRepository.findAllByRoomIdOrderByIdAsc(roomId);
        var courses = courseRepository.findAllByRoomIdOrderByIdAsc(roomId);
        var summaries = courses.stream().map(c -> new RoomMainResponse.CourseSummary(c.getId(), c.getName(), c.getType().name(), c.getId().intValue(), placeRepository.countByCourseId(c.getId()))).toList();
        String reason = room.getStatus() != RoomStatus.COLLECTING ? "NOT_COLLECTING" : member.getRole() != MemberRole.HOST ? "HOST_ONLY" : courses.isEmpty() ? "NO_COURSES" : courses.stream().anyMatch(c -> placeRepository.countByCourseId(c.getId()) == 0) ? "COURSE_WITHOUT_PLACES" : null;
        return new RoomMainResponse(room.getId(), room.getName(), room.getMeetingDate(), room.getRegion(), room.getStatus(), members.size(), 6, members.stream().map(m -> new RoomMainResponse.Avatar(m.getNickname().substring(0, 1))).toList(), new RoomMainResponse.Me(member.getId(), member.getNickname(), member.getRole().name()), "/invitations/" + room.getInviteCode(), room.getStatus() == RoomStatus.COLLECTING, room.getStatus() == RoomStatus.COLLECTING && courses.size() < 5, room.getStatus() == RoomStatus.COLLECTING && member.getRole() == MemberRole.HOST, summaries, reason == null, reason, courses.size() > 0 && courses.stream().allMatch(c -> placeRepository.countByCourseId(c.getId()) == 1));
    }
}
