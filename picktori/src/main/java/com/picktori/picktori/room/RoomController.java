package com.picktori.picktori.room;

import com.picktori.picktori.room.dto.CreateRoomRequest;
import com.picktori.picktori.room.dto.CreateRoomResponse;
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
}