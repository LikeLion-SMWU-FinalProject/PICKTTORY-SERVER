package com.picktori.picktori.room;

import com.picktori.picktori.exception.ApiException;
import com.picktori.picktori.room.dto.CreateRoomRequest;
import com.picktori.picktori.room.dto.CreateRoomResponse;
import com.picktori.picktori.room.dto.JoinRoomRequest;
import com.picktori.picktori.room.dto.UpdateRoomRequest;
import com.picktori.picktori.room.dto.MemberResponse;
import com.picktori.picktori.auth.MemberSessionResolver;
import jakarta.servlet.http.HttpServletRequest;
import com.picktori.picktori.member.MemberRole;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;
    private final MemberSessionResolver sessionResolver;

    @Value("${app.cookie.secure:true}")
    private boolean secureCookie;

    @PostMapping
    public ResponseEntity<CreateRoomResponse> createRoom(
            @Valid @RequestBody CreateRoomRequest request
    ) {
        CreateRoomResult result = roomService.createRoom(request);

        ResponseCookie cookie = ResponseCookie
                .from(
                        "member_token_" + result.room().getId(),
                        result.token()
                )
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite(secureCookie ? "None" : "Lax")
                .path("/api")
                .maxAge(Duration.ofDays(30))
                .build();

        return ResponseEntity.status(201)
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(CreateRoomResponse.from(result.room()));
    }

    @PostMapping("/invitations/{inviteCode}/join")
    public ResponseEntity<com.picktori.picktori.room.dto.JoinRoomResponse> join(@PathVariable String inviteCode,
                                                                                @Valid @RequestBody JoinRoomRequest request) {
        JoinRoomResult result = roomService.joinRoom(inviteCode, request);
        ResponseCookie cookie = ResponseCookie.from("member_token_" + result.room().getId(), result.token())
                .httpOnly(true).secure(secureCookie).sameSite(secureCookie ? "None" : "Lax").path("/api")
                .maxAge(Duration.ofDays(30)).build();
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new com.picktori.picktori.room.dto.JoinRoomResponse(result.room().getId(), result.member().getId(), result.member().getNickname(), result.member().getRole().name(), result.room().getStatus(), result.entryType()));
    }

    @GetMapping("/invitations/{inviteCode}")
    public com.picktori.picktori.room.dto.InvitationResponse invitation(@PathVariable String inviteCode) {
        return roomService.invitation(inviteCode);
    }

    @GetMapping("/{roomId}")
    public com.picktori.picktori.room.dto.RoomMainResponse main(@PathVariable Long roomId, HttpServletRequest request) {
        return roomService.main(roomId, sessionResolver.resolve(request, roomId));
    }

    @PatchMapping("/{roomId}")
    public com.picktori.picktori.room.dto.UpdateScheduleResponse update(@PathVariable Long roomId, @Valid @RequestBody UpdateRoomRequest request, HttpServletRequest httpRequest) {
        sessionResolver.resolve(httpRequest, roomId);
        if (request.meetingDate() == null && request.region() == null)
            throw new IllegalArgumentException("수정할 항목을 하나 이상 전달해 주세요.");
        Room room = roomService.updateSchedule(roomId, request.meetingDate(), request.region());
        return new com.picktori.picktori.room.dto.UpdateScheduleResponse(room.getId(), room.getName(), room.getMeetingDate(), room.getRegion(), room.getStatus());
    }

    @PatchMapping("/{roomId}/name")
    public com.picktori.picktori.room.dto.UpdateRoomNameResponse updateName(@PathVariable Long roomId, @Valid @RequestBody com.picktori.picktori.room.dto.UpdateRoomNameRequest request, HttpServletRequest httpRequest) {
        if (sessionResolver.resolve(httpRequest, roomId).getRole() != MemberRole.HOST)
            throw new ApiException(403, "ROOM_ACCESS_DENIED", "약속 이름은 방장만 수정할 수 있습니다.");
        Room room = roomService.rename(roomId, request.name());
        return new com.picktori.picktori.room.dto.UpdateRoomNameResponse(room.getId(), room.getName());
    }

    @GetMapping("/{roomId}/members")
    public com.picktori.picktori.room.dto.MemberListResponse members(@PathVariable Long roomId, HttpServletRequest httpRequest) {
        if (sessionResolver.resolve(httpRequest, roomId).getRole() != MemberRole.HOST)
            throw new ApiException(403, "ROOM_ACCESS_DENIED", "방장만 조회할 수 있습니다.");
        java.util.List<MemberResponse> members = roomService.members(roomId).stream().map(MemberResponse::from).toList();
        return new com.picktori.picktori.room.dto.MemberListResponse(roomId, members.size(), 6, members);
    }
}
