package com.picktori.picktori.room;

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
                .sameSite("Lax")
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
                .httpOnly(true).secure(secureCookie).sameSite("Lax").path("/api")
                .maxAge(Duration.ofDays(30)).build();
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new com.picktori.picktori.room.dto.JoinRoomResponse(result.room().getId(), result.member().getId(), result.member().getNickname(), result.member().getRole().name(), result.room().getStatus(), result.entryType()));
    }

    @GetMapping("/invitations/{inviteCode}")
    public com.picktori.picktori.room.dto.InvitationResponse invitation(@PathVariable String inviteCode) {
        return roomService.invitation(inviteCode);
    }

    @PatchMapping("/{roomId}")
    public CreateRoomResponse update(@PathVariable Long roomId, @Valid @RequestBody UpdateRoomRequest request, HttpServletRequest httpRequest) {
        if (sessionResolver.resolve(httpRequest, roomId).getRole() != MemberRole.HOST) throw new IllegalArgumentException("방장만 수정할 수 있습니다.");
        return CreateRoomResponse.from(roomService.updateRoom(roomId, request.name(), request.meetingDate(), request.region()));
    }

    @GetMapping("/{roomId}/members")
    public java.util.List<MemberResponse> members(@PathVariable Long roomId, HttpServletRequest httpRequest) {
        if (sessionResolver.resolve(httpRequest, roomId).getRole() != MemberRole.HOST) throw new IllegalArgumentException("방장만 조회할 수 있습니다.");
        return roomService.members(roomId).stream().map(MemberResponse::from).toList();
    }
}
