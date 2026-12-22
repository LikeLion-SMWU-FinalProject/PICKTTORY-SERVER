package com.picktori.picktori.pick;

import com.picktori.picktori.exception.ApiException;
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
        lock(roomId);
        Member m = sessions.resolve(req, roomId);
        if (!m.getId().equals(memberId)) throw new IllegalArgumentException("잘못된 참여자입니다.");
        var grouped = new LinkedHashMap<Long, List<Long>>();
        for (var id : r.placeIds()) {
            var place = places.findById(id).orElseThrow(() -> new IllegalArgumentException("장소를 찾을 수 없습니다."));
            grouped.computeIfAbsent(place.getCourse().getId(), k -> new ArrayList<>()).add(id);
        }
        submitAll(roomId, new SubmitVotesRequest(grouped.entrySet().stream()
                .map(e -> new SubmitVotesRequest.VoteSelection(e.getKey(), e.getValue())).toList()), req);
    }

    @PutMapping("/rooms/{roomId}/picking")
    public void startPicking(@PathVariable Long roomId, HttpServletRequest req) {
        lock(roomId);
        var methods = courses.findAllByRoomIdOrderByIdAsc(roomId).stream()
                .filter(c -> places.countByCourseId(c.getId()) > 1)
                .map(c -> new PickingStartRequest.CourseMethod(c.getId(), "VOTE")).toList();
        start(roomId, new PickingStartRequest(methods), req);
    }

    private Room lock(Long id) {
        return rooms.findLockedById(id).orElseThrow(com.picktori.picktori.exception.RoomNotFoundException::new);
    }

    // Older rooms only persisted results for automatic and roulette decisions.
    private String method(Course course) {
        return courseDecisions.findByRoomIdAndCourseId(course.getRoom().getId(), course.getId())
                .map(d -> d.getMethod().name())
                .orElseGet(() -> courseResults.findByCourseId(course.getId())
                        .map(r -> r.getDecisionMethod().name()).orElse("VOTE"));
    }

    @PostMapping("/rooms/{roomId}/picking/start")
    public PickingStartResponse start(@PathVariable Long roomId, @Valid @RequestBody PickingStartRequest request, HttpServletRequest req) {
        var room = lock(roomId);
        var member = sessions.resolve(req, roomId);
        if (member.getRole() != MemberRole.HOST) throw new ApiException(403, "ROOM_ACCESS_DENIED", "같이 고르기는 방장만 시작할 수 있습니다.");
        if (room.getStatus() != RoomStatus.COLLECTING)
            throw new IllegalArgumentException("이미 고르기가 시작되었습니다.");
        var requested = new HashSet<Long>();
        for (var entry : request.courseMethods()) {
            if (!requested.add(entry.courseId()))
                throw new IllegalArgumentException("중복된 코스입니다.");
        }
        var list = courses.findAllByRoomIdOrderByIdAsc(roomId);
        if (list.isEmpty()) throw new IllegalArgumentException("코스가 1개 이상이고 모든 코스에 장소가 한 곳 이상 있어야 합니다.");
        var out = new java.util.ArrayList<PickingStartResponse.CourseProgress>();
        boolean hasVote = false;
        for (var c : list) {
            var ps = places.findAllByCourseIdOrderByIdAsc(c.getId());
            if (ps.isEmpty()) throw new IllegalArgumentException("코스가 1개 이상이고 모든 코스에 장소가 한 곳 이상 있어야 합니다.");
            if (ps.size() == 1) {
                if (requested.remove(c.getId()) && request.courseMethods().stream()
                        .anyMatch(x -> x.courseId().equals(c.getId()) && !"AUTO".equals(x.method())))
                    throw new IllegalArgumentException("단일 장소는 자동 확정됩니다.");
                var p = ps.get(0);
                saveResult(new com.picktori.picktori.result.CourseResult(c, p, com.picktori.picktori.result.CourseResult.DecisionMethod.AUTO, "SINGLE_PLACE"));
                out.add(new PickingStartResponse.CourseProgress(c.getId(), "AUTO", "CONFIRMED", p.getId()));
            } else {
                requested.remove(c.getId());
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
        if (!requested.isEmpty()) throw new IllegalArgumentException("코스 구성이 변경되었습니다.");
        for (var m : members.findAllByRoomIdOrderByIdAsc(roomId))
            pickingParticipants.save(new PickingParticipant(room, m));
        for (var item : out)
            courseDecisions.save(new CourseDecision(room, courses.getReferenceById(item.courseId()),
                    CourseDecision.Method.valueOf(item.decisionMethod()), CourseDecision.Progress.valueOf(item.status())));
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
            if ("VOTE".equals(method(c)))
                voting.add(new MyVotesResponse.VotingCourse(c.getId(), c.getName(), c.getType().name(), c.getId().intValue(), ps.stream().map(p -> new MyVotesResponse.Candidate(p.getId(), p.getName(), p.getDong(), p.getRecommendation(), p.getMapUrl())).toList()));
        }
        var mine = votes.findAllByMemberId(m.getId());
        var grouped = mine.stream().collect(java.util.stream.Collectors.groupingBy(v -> v.getCourse().getId(), java.util.LinkedHashMap::new, java.util.stream.Collectors.mapping(v -> v.getPlace().getId(), java.util.stream.Collectors.toList())));
        var selections = grouped.entrySet().stream().map(e -> new MyVotesResponse.MyVote(e.getKey(), e.getValue())).toList();
        var submittedAt = mine.stream().map(Vote::getCreatedAt).filter(java.util.Objects::nonNull).max(java.time.Instant::compareTo).orElse(null);
        return new MyVotesResponse(roomId, room.getStatus(), !selections.isEmpty(), submittedAt, room.getStatus() == RoomStatus.PICKING, !voting.isEmpty() ? voting : List.of(), selections);
    }

    @GetMapping("/rooms/{roomId}/votes/status")
    public Map<Long, Long> status(@PathVariable Long roomId, HttpServletRequest req) {
        sessions.resolve(req, roomId);
        Map<Long, Long> m = new HashMap<>();
        votes.findAllByCourseRoomId(roomId).forEach(v -> m.put(v.getPlace().getId(), votes.countByPlaceId(v.getPlace().getId())));
        return m;
    }

    @GetMapping("/rooms/{roomId}/picking")
    public PickingStatusResponse picking(@PathVariable Long roomId, HttpServletRequest req) {
        Member me = sessions.resolve(req, roomId);
        var room = rooms.findById(roomId).orElseThrow();
        if (room.getStatus() == RoomStatus.COLLECTING) throw new IllegalArgumentException("아직 고르기가 시작되지 않았습니다.");
        var participants = members.findAllByRoomIdOrderByIdAsc(roomId);
        var submittedIds = votes.submittedIds(roomId);
        var unsubmitted = participants.stream().filter(p -> !submittedIds.contains(p.getId())).map(Member::getNickname).toList();
        var coursesList = courses.findAllByRoomIdOrderByIdAsc(roomId);
        var courseStatuses = coursesList.stream().map(c -> {
            String decision = method(c);
            boolean active = "VOTE".equals(decision) && room.getStatus() == RoomStatus.PICKING;
            return new PickingStatusResponse.CourseStatus(c.getId(), c.getName(), c.getType().name(),
                    decision, active ? "VOTING" : "CONFIRMED");
        }).toList();
        boolean hasVotes = !submittedIds.isEmpty();
        return new PickingStatusResponse(roomId, room.getName(), room.getStatus(), "/invitations/" + room.getInviteCode(), participants.size(), submittedIds.size(), unsubmitted, new PickingStatusResponse.Me(submittedIds.contains(me.getId()), room.getStatus() == RoomStatus.PICKING && !courseStatuses.isEmpty()), me.getRole() == MemberRole.HOST && room.getStatus() == RoomStatus.PICKING && hasVotes, room.getStatus() == RoomStatus.PICKING && !unsubmitted.isEmpty(), courseStatuses);
    }

    @PostMapping("/rooms/{roomId}/picking/close")
    public PickingCloseResponse close(@PathVariable Long roomId, HttpServletRequest req) {
        var room = lock(roomId);
        Member me = sessions.resolve(req, roomId);
        if (me.getRole() != MemberRole.HOST) throw new ApiException(403, "ROOM_ACCESS_DENIED", "투표는 방장만 조기 마감할 수 있습니다.");

        var participants = members.findAllByRoomIdOrderByIdAsc(roomId);
        int submitted = votes.submittedIds(roomId).size();
        if (room.getStatus() != RoomStatus.PICKING && room.getStatus() != RoomStatus.FINALIZING)
            return new PickingCloseResponse(roomId, room.getStatus(), submitted, participants.size());
        if (submitted == 0) throw new IllegalArgumentException("투표를 제출한 사람이 1명 이상이어야 마감할 수 있습니다.");
        finish(room);
        return new PickingCloseResponse(roomId, room.getStatus(), submitted, participants.size());
    }

    private void finish(Room room) {
        long roomId = room.getId();
        courseDecisions.findAllByRoomId(roomId).forEach(CourseDecision::confirm);
        for (var c : courses.findAllByRoomIdOrderByIdAsc(roomId)) {
            if (courseResults.findByCourseId(c.getId()).isPresent()) continue;
            var ps = places.findAllByCourseIdOrderByIdAsc(c.getId());
            if (ps.size() == 1) {
                courseResults.save(new com.picktori.picktori.result.CourseResult(c, ps.get(0), com.picktori.picktori.result.CourseResult.DecisionMethod.AUTO, "SINGLE_PLACE"));
                continue;
            }
            var counts = new HashMap<Long, Long>();
            for (Place place : ps) counts.put(place.getId(), votes.countByPlaceId(place.getId()));
            long max = Collections.max(counts.values());
            var tied = ps.stream().filter(p -> counts.get(p.getId()) == max).toList();
            var selected = tied.get(random.nextInt(tied.size()));
            courseResults.save(new com.picktori.picktori.result.CourseResult(c, selected, com.picktori.picktori.result.CourseResult.DecisionMethod.VOTE, tied.size() > 1 ? "VOTE_TIE_ROULETTE" : "VOTE_WINNER").candidates(tied.size() > 1 ? tied.stream().map(Place::getId).toList() : List.of()));
        }
        room.changeStatus(RoomStatus.COMPLETED);
    }

    @PutMapping("/rooms/{roomId}/votes/me")
    public VoteSubmitResponse submitAll(@PathVariable Long roomId, @Valid @RequestBody SubmitVotesRequest request, HttpServletRequest req) {
        var room = lock(roomId);
        Member m = sessions.resolve(req, roomId);

        if (room.getStatus() != RoomStatus.PICKING)
            throw new IllegalArgumentException("현재 상태에서는 투표를 제출하거나 수정할 수 없습니다.");
        var snapshot = pickingParticipants.findAllByRoomId(roomId);
        if (!snapshot.isEmpty() && snapshot.stream().noneMatch(p -> p.getMember().getId().equals(m.getId())))
            throw new ApiException(403, "ROOM_ACCESS_DENIED", "고르기 참여자가 아닙니다.");
        var expected = new HashSet<Long>();
        for (var course : courses.findAllByRoomIdOrderByIdAsc(roomId))
            if ("VOTE".equals(method(course))) expected.add(course.getId());
        var replacements = new ArrayList<Vote>();
        for (var selection : request.votes()) {
            if (!expected.remove(selection.courseId()) ||
                    new HashSet<>(selection.placeIds()).size() != selection.placeIds().size())
                throw new IllegalArgumentException("투표할 코스와 선택한 장소를 확인해 주세요.");
            for (Long pid : selection.placeIds()) {
                var place = places.findById(pid).orElseThrow(() -> new IllegalArgumentException("장소를 찾을 수 없습니다."));
                if (!place.getCourse().getId().equals(selection.courseId()))
                    throw new IllegalArgumentException("투표할 코스와 선택한 장소를 확인해 주세요.");
                replacements.add(new Vote(m, place));
            }
        }
        if (!expected.isEmpty()) throw new IllegalArgumentException("모든 투표 코스에 선택이 필요합니다.");
        votes.deleteAllByMemberId(m.getId());
        votes.flush();
        votes.saveAll(replacements);
        int submitted = votes.submittedIds(roomId).size();
        int participants = members.findAllByRoomIdOrderByIdAsc(roomId).size();
        if (submitted == participants) finish(room);
        return new VoteSubmitResponse(roomId, room.getStatus(), true, java.time.Instant.now(), submitted, participants);
    }

    private com.picktori.picktori.result.CourseResult saveResult(com.picktori.picktori.result.CourseResult result) {
        return courseResults.findByCourseId(result.getCourse().getId()).orElseGet(() -> courseResults.save(result));
    }
}
