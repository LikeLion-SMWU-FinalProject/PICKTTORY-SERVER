package com.picktori.picktori.result;

import com.picktori.picktori.course.*;
import com.picktori.picktori.room.*;
import com.picktori.picktori.pick.*;
import com.picktori.picktori.auth.MemberSessionResolver;
import com.picktori.picktori.member.MemberRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ResultController {
    private final RoomRepository rooms;
    private final CourseRepository courses;
    private final PlaceRepository places;
    private final VoteRepository votes;
    private final MemberRepository members;
    private final MemberSessionResolver sessions;
    private final ShareLinkRepository shareLinks;
    private final CourseResultRepository courseResults;

    @GetMapping("/rooms/{roomId}/result")
    public ParticipantResultResponse result(@PathVariable Long roomId, HttpServletRequest req) {
        var me = sessions.resolve(req, roomId);
        Room r = rooms.findById(roomId).orElseThrow();
        if (r.getStatus() != RoomStatus.COMPLETED) throw new IllegalArgumentException("아직 약속 결과가 준비되지 않았습니다.");
        var ms = members.findAllByRoomIdOrderByIdAsc(roomId);
        var cs = courses.findAllByRoomIdOrderByIdAsc(roomId).stream().map(c -> {
            var saved = courseResults.findByCourseId(c.getId()).orElse(null);
            var p = saved == null ? null : saved.getSelectedPlace();
            return new ParticipantResultResponse.Course(c.getId(), c.getName(), c.getType().name(), c.getId().intValue(), p == null ? null : new ParticipantResultResponse.Place(p.getId(), p.getName(), p.getAddress(), p.getDong(), p.getCategory(), p.getLatitude(), p.getLongitude(), p.getMapUrl()));
        }).toList();
        return new ParticipantResultResponse(roomId, r.getName(), r.getMeetingDate(), r.getRegion(), r.getStatus(), ms.size(), ms.stream().map(x -> new ParticipantResultResponse.Avatar(x.getNickname().substring(0, 1))).toList(), new ParticipantResultResponse.Me(me.getId(), me.getNickname(), me.getRole().name()), cs);
    }

    @GetMapping("/rooms/{roomId}/pick-result")
    public Map<String, Object> pickResult(@PathVariable Long roomId, HttpServletRequest req) {
        sessions.resolve(req, roomId);
        return data(roomId);
    }

    @GetMapping("/rooms/{roomId}/progress")
    public Map<String, Object> progress(@PathVariable Long roomId, HttpServletRequest req) {
        sessions.resolve(req, roomId);
        return data(roomId);
    }

    @GetMapping("/rooms/{roomId}/roulette-result")
    public Map<String, Object> roulette(@PathVariable Long roomId) {
        return data(roomId);
    }

    @GetMapping("/rooms/{roomId}/share")
    public Map<String, String> share(@PathVariable Long roomId) {
        Room r = rooms.findById(roomId).orElseThrow();
        return Map.of("inviteCode", r.getInviteCode(), "sharePath", "/rooms/" + r.getInviteCode() + "/result");
    }

    @PostMapping("/rooms/{roomId}/result/share-link")
    public ShareLinkResponse createShareLink(@PathVariable Long roomId, HttpServletRequest req) {
        sessions.resolve(req, roomId);
        Room r = rooms.findById(roomId).orElseThrow();
        if (r.getStatus() != RoomStatus.COMPLETED) throw new IllegalArgumentException("약속이 완성된 후 결과를 공유할 수 있습니다.");
        ShareLink link = shareLinks.findByRoomId(roomId).orElseGet(() -> shareLinks.save(new ShareLink(r)));
        long count = courses.findAllByRoomIdOrderByIdAsc(roomId).stream().filter(c -> places.countByCourseId(c.getId()) > 0).count();
        return new ShareLinkResponse(roomId, "/results/" + link.getCode(), new ShareLinkResponse.ShareInfo(r.getName(), r.getMeetingDate(), r.getRegion(), count));
    }

    @GetMapping("/public/rooms/{inviteCode}/result")
    public Map<String, Object> publicResult(@PathVariable String inviteCode) {
        return data(rooms.findByInviteCode(inviteCode).orElseThrow().getId());
    }

    @GetMapping("/shared-results/{shareCode}")
    public SharedResultResponse shared(@PathVariable String shareCode) {
        var link = shareLinks.findByCode(shareCode).orElseThrow(() -> new IllegalArgumentException("공유된 약속 결과를 찾을 수 없습니다."));
        var room = link.getRoom();
        if (room.getStatus() != RoomStatus.COMPLETED) throw new IllegalArgumentException("공유된 약속 결과를 찾을 수 없습니다.");
        var list = courses.findAllByRoomIdOrderByIdAsc(room.getId()).stream().map(c -> {
            var p = courseResults.findByCourseId(c.getId()).map(CourseResult::getSelectedPlace).orElse(null);
            return new SharedResultResponse.Course(c.getName(), c.getType().name(), c.getId().intValue(), p == null ? null : new SharedResultResponse.SelectedPlace(p.getName(), p.getAddress(), p.getDong(), p.getCategory(), p.getLatitude(), p.getLongitude(), p.getMapUrl()));
        }).toList();
        return new SharedResultResponse(room.getName(), room.getMeetingDate(), room.getRegion(), list);
    }

    @GetMapping("/rooms/{roomId}/picking/results")
    public PickingResultsResponse pickingResults(@PathVariable Long roomId, HttpServletRequest req) {
        sessions.resolve(req, roomId);
        Room r = rooms.findById(roomId).orElseThrow();
        if (r.getStatus() != RoomStatus.COMPLETED) throw new IllegalArgumentException("아직 고르기 결과가 준비되지 않았습니다.");
        var result = new ArrayList<PickingResultsResponse.CourseResult>();
        int submitted = votes.submittedIds(roomId).size();
        for (var c : courses.findAllByRoomIdOrderByIdAsc(roomId)) {
            var ps = places.findAllByCourseIdOrderByIdAsc(c.getId());
            var pr = ps.stream().map(p -> new PickingResultsResponse.PlaceResult(p.getId(), p.getName(), votes.countByPlaceId(p.getId()))).toList();
            var saved = courseResults.findByCourseId(c.getId()).orElse(null);
            Long selected = saved == null ? null : saved.getSelectedPlace().getId();
            String method = saved == null ? (ps.size() == 1 ? "AUTO" : "VOTE") : saved.getDecisionMethod().name();
            String reason = saved == null ? (ps.size() == 1 ? "SINGLE_PLACE" : "VOTE_WINNER") : saved.getConfirmationReason();
            result.add(new PickingResultsResponse.CourseResult(c.getId(), c.getName(), c.getType().name(), c.getId().intValue(), method, reason, selected, saved == null ? List.of() : saved.getRouletteCandidatePlaceIds(), pr));
        }
        return new PickingResultsResponse(roomId, r.getName(), r.getStatus(), (int) members.countByRoomId(roomId), submitted, result);
    }

    private Map<String, Object> data(Long id) {
        Room r = rooms.findById(id).orElseThrow();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("roomId", r.getId());
        out.put("name", r.getName());
        out.put("meetingDate", r.getMeetingDate());
        out.put("region", r.getRegion());
        out.put("status", r.getStatus());
        out.put("courses", courses.findAllByRoomIdOrderByIdAsc(id));
        return out;
    }
}
