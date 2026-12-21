package com.picktori.picktori.pick;

import com.picktori.picktori.course.*;
import com.picktori.picktori.member.*;
import com.picktori.picktori.room.*;
import com.picktori.picktori.auth.MemberSessionResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.security.SecureRandom;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Transactional
public class VoteController {
    private final VoteRepository votes;
    private final PlaceRepository places;
    private final MemberRepository members;
    private final RoomRepository rooms;
    private final MemberSessionResolver sessions;
    private final com.picktori.picktori.course.CourseRepository courses;
    private final com.picktori.picktori.result.CourseResultRepository courseResults;
    private final PickingParticipantRepository pickingParticipants;
    private final CourseDecisionRepository courseDecisions;
    private final SecureRandom random = new SecureRandom();

    @PostMapping("/rooms/{roomId}/votes")
    public void submit(@PathVariable Long roomId, @RequestParam Long memberId, @Valid @RequestBody VoteRequest r, HttpServletRequest req) {
        Member m = sessions.resolve(req, roomId);
        if (!m.getId().equals(memberId)) throw new IllegalArgumentException("잘못된 참여자입니다.");
        votes.deleteAll(votes.findAllByMemberId(memberId));
        for (Long id : r.placeIds()) votes.save(new Vote(m, places.findById(id).orElseThrow()));
    }

    @PutMapping("/rooms/{roomId}/picking")
    public void startPicking(@PathVariable Long roomId) {
        rooms.findById(roomId).orElseThrow().changeStatus(RoomStatus.PICKING);
    }

    @PostMapping("/rooms/{roomId}/picking/start")
    public PickingStartResponse start(@PathVariable Long roomId, @Valid @RequestBody PickingStartRequest request, HttpServletRequest req) {
        var member = sessions.resolve(req, roomId);
        if (member.getRole() != MemberRole.HOST) throw new IllegalArgumentException("같이 고르기는 방장만 시작할 수 있습니다.");
        var room = rooms.findById(roomId).orElseThrow();
        var list = courses.findAllByRoomIdOrderByIdAsc(roomId);
        if (list.isEmpty()) throw new IllegalArgumentException("코스가 1개 이상이고 모든 코스에 장소가 한 곳 이상 있어야 합니다.");
        var out = new java.util.ArrayList<PickingStartResponse.CourseProgress>();
        boolean hasVote = false;
        for (var c : list) {
            var ps = places.findAllByCourseIdOrderByIdAsc(c.getId());
            if (ps.isEmpty()) throw new IllegalArgumentException("코스가 1개 이상이고 모든 코스에 장소가 한 곳 이상 있어야 합니다.");
            if (ps.size() == 1) {
                var p = ps.get(0);
                saveResult(new com.picktori.picktori.result.CourseResult(c, p, com.picktori.picktori.result.CourseResult.DecisionMethod.AUTO, "SINGLE_PLACE"));
                out.add(new PickingStartResponse.CourseProgress(c.getId(), "AUTO", "CONFIRMED", p.getId()));
            } else {
                var method = request.courseMethods().stream().filter(x -> x.courseId().equals(c.getId())).findFirst().orElse(null);
                if (method == null || !(method.method().equals("VOTE") || method.method().equals("ROULETTE")))
                    throw new IllegalArgumentException("코스 또는 장소 구성이 변경되었습니다.");
                if (method.method().equals("ROULETTE")) {
                    var selected = ps.get(random.nextInt(ps.size()));
                    var result = new com.picktori.picktori.result.CourseResult(c, selected, com.picktori.picktori.result.CourseResult.DecisionMethod.ROULETTE, "ROULETTE").candidates(ps.stream().map(Place::getId).toList());
                    saveResult(result);
                } else {
                    hasVote = true;
                }
                out.add(new PickingStartResponse.CourseProgress(c.getId(), method.method(), method.method().equals("VOTE") ? "VOTING" : "CONFIRMED", method.method().equals("ROULETTE") ? courseResults.findByCourseId(c.getId()).orElseThrow().getSelectedPlace().getId() : null));
            }
        }
        room.changeStatus(hasVote ? RoomStatus.PICKING : RoomStatus.COMPLETED);
        return new PickingStartResponse(roomId, room.getStatus(), members.findAllByRoomIdOrderByIdAsc(roomId).size(), out);
    }

    @GetMapping("/rooms/{roomId}/votes/me")
    public MyVotesResponse mine(@PathVariable Long roomId, HttpServletRequest req) {
        Member m = sessions.resolve(req, roomId);
        var room = rooms.findById(roomId).orElseThrow();
        if (room.getStatus() == RoomStatus.COLLECTING) throw new IllegalArgumentException("아직 고르기가 시작되지 않았습니다.");
        var allCourses = courses.findAllByRoomIdOrderByIdAsc(roomId);
        var voting = new ArrayList<MyVotesResponse.VotingCourse>();
        for (var c : allCourses) {
            var ps = places.findAllByCourseIdOrderByIdAsc(c.getId());
            if (ps.size() > 1)
                voting.add(new MyVotesResponse.VotingCourse(c.getId(), c.getName(), c.getType().name(), c.getId().intValue(), ps.stream().map(p -> new MyVotesResponse.Candidate(p.getId(), p.getName(), null, p.getRecommendation(), "")).toList()));
        }
        var mine = votes.findAllByMemberId(m.getId());
        var grouped = mine.stream().collect(java.util.stream.Collectors.groupingBy(v -> v.getCourse().getId(), java.util.LinkedHashMap::new, java.util.stream.Collectors.mapping(v -> v.getPlace().getId(), java.util.stream.Collectors.toList())));
        var selections = grouped.entrySet().stream().map(e -> new MyVotesResponse.MyVote(e.getKey(), e.getValue())).toList();
        var submittedAt = mine.stream().map(Vote::getCreatedAt).filter(java.util.Objects::nonNull).max(java.time.Instant::compareTo).orElse(null);
        return new MyVotesResponse(roomId, room.getStatus(), !selections.isEmpty(), submittedAt, room.getStatus() == RoomStatus.PICKING, !voting.isEmpty() ? voting : List.of(), selections);
    }

    @GetMapping("/rooms/{roomId}/votes/status")
    public Map<Long, Long> status(@PathVariable Long roomId) {
        Map<Long, Long> m = new HashMap<>();
        votes.findAll().forEach(v -> m.put(v.getPlace().getId(), votes.countByPlaceId(v.getPlace().getId())));
        return m;
    }

    @GetMapping("/rooms/{roomId}/picking")
    public PickingStatusResponse picking(@PathVariable Long roomId, HttpServletRequest req) {
        Member me = sessions.resolve(req, roomId);
        var room = rooms.findById(roomId).orElseThrow();
        if (room.getStatus() == RoomStatus.COLLECTING) throw new IllegalArgumentException("아직 고르기가 시작되지 않았습니다.");
        var participants = members.findAllByRoomIdOrderByIdAsc(roomId);
        var submittedIds = votes.findAll().stream().map(v -> v.getMember().getId()).distinct().toList();
        var unsubmitted = participants.stream().filter(p -> !submittedIds.contains(p.getId())).map(Member::getNickname).toList();
        var coursesList = courses.findAllByRoomIdOrderByIdAsc(roomId);
        var courseStatuses = coursesList.stream().map(c -> {
            long count = places.countByCourseId(c.getId());
            return new PickingStatusResponse.CourseStatus(c.getId(), c.getName(), c.getType().name(), count > 1 ? "VOTE" : "AUTO", count > 1 ? "VOTING" : "CONFIRMED");
        }).toList();
        boolean hasVotes = !submittedIds.isEmpty();
        return new PickingStatusResponse(roomId, room.getName(), room.getStatus(), "/invitations/" + room.getInviteCode(), participants.size(), submittedIds.size(), unsubmitted, new PickingStatusResponse.Me(submittedIds.contains(me.getId()), room.getStatus() == RoomStatus.PICKING && !courseStatuses.isEmpty()), me.getRole() == MemberRole.HOST && room.getStatus() == RoomStatus.PICKING && hasVotes, room.getStatus() == RoomStatus.PICKING && !unsubmitted.isEmpty(), courseStatuses);
    }

    @PostMapping("/rooms/{roomId}/picking/close")
    public PickingCloseResponse close(@PathVariable Long roomId, HttpServletRequest req) {
        Member me = sessions.resolve(req, roomId);
        if (me.getRole() != MemberRole.HOST) throw new IllegalArgumentException("투표는 방장만 조기 마감할 수 있습니다.");
        var room = rooms.findById(roomId).orElseThrow();
        var participants = members.findAllByRoomIdOrderByIdAsc(roomId);
        int submitted = (int) votes.findAll().stream().map(v -> v.getMember().getId()).distinct().count();
        if (room.getStatus() != RoomStatus.PICKING)
            return new PickingCloseResponse(roomId, room.getStatus(), submitted, participants.size());
        if (submitted == 0) throw new IllegalArgumentException("투표를 제출한 사람이 1명 이상이어야 마감할 수 있습니다.");
        for (var c : courses.findAllByRoomIdOrderByIdAsc(roomId)) {
            if (courseResults.findByCourseId(c.getId()).isPresent()) continue;
            var ps = places.findAllByCourseIdOrderByIdAsc(c.getId());
            if (ps.size() == 1) {
                courseResults.save(new com.picktori.picktori.result.CourseResult(c, ps.get(0), com.picktori.picktori.result.CourseResult.DecisionMethod.AUTO, "SINGLE_PLACE"));
                continue;
            }
            long max = ps.stream().mapToLong(v -> votes.countByPlaceId(v.getId())).max().orElse(0);
            var tied = ps.stream().filter(p -> votes.countByPlaceId(p.getId()) == max).toList();
            var selected = tied.get(random.nextInt(tied.size()));
            courseResults.save(new com.picktori.picktori.result.CourseResult(c, selected, com.picktori.picktori.result.CourseResult.DecisionMethod.VOTE, tied.size() > 1 ? "VOTE_TIE_ROULETTE" : "VOTE_WINNER").candidates(tied.stream().map(Place::getId).toList()));
        }
        room.changeStatus(RoomStatus.COMPLETED);
        return new PickingCloseResponse(roomId, room.getStatus(), submitted, participants.size());
    }

    @PutMapping("/rooms/{roomId}/votes/me")
    public VoteSubmitResponse submitAll(@PathVariable Long roomId, @Valid @RequestBody SubmitVotesRequest request, HttpServletRequest req) {
        Member m = sessions.resolve(req, roomId);
        var room = rooms.findById(roomId).orElseThrow();
        if (room.getStatus() != RoomStatus.PICKING)
            throw new IllegalArgumentException("현재 상태에서는 투표를 제출하거나 수정할 수 없습니다.");
        votes.deleteAllByMemberId(m.getId());
        for (var selection : request.votes()) {
            var course = courses.findById(selection.courseId()).orElseThrow();
            if (course.getRoom().getId() != roomId) throw new IllegalArgumentException("투표할 코스와 선택한 장소를 확인해 주세요.");
            for (Long pid : selection.placeIds()) {
                var p = places.findById(pid).orElseThrow();
                if (p.getCourse().getId() != selection.courseId())
                    throw new IllegalArgumentException("투표할 코스와 선택한 장소를 확인해 주세요.");
                votes.save(new Vote(m, p));
            }
        }
        int submitted = (int) votes.findAll().stream().map(v -> v.getMember().getId()).distinct().count();
        int participants = members.findAllByRoomIdOrderByIdAsc(roomId).size();
        if (submitted >= participants) room.changeStatus(RoomStatus.FINALIZING);
        return new VoteSubmitResponse(roomId, room.getStatus(), true, java.time.Instant.now(), submitted, participants);
    }

    private com.picktori.picktori.result.CourseResult saveResult(com.picktori.picktori.result.CourseResult result) {
        return courseResults.findByCourseId(result.getCourse().getId()).orElseGet(() -> courseResults.save(result));
    }
}
