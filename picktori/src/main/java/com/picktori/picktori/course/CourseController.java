package com.picktori.picktori.course;

import com.picktori.picktori.course.dto.*;
import com.picktori.picktori.room.RoomRepository;
import com.picktori.picktori.auth.MemberSessionResolver;
import com.picktori.picktori.exception.CourseNotFoundException;
import com.picktori.picktori.exception.RoomNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CourseController {
    private final CourseRepository courses;
    private final PlaceRepository places;
    private final RoomRepository rooms;
    private final MemberSessionResolver sessions;
    private final KakaoPlaceSearchClient kakaoPlaceSearchClient;
    private final ReferencePlaceRepository referencePlaces;
    private final KakaoPlaceRepository kakaoPlaces;

    @PostMapping("/rooms/{roomId}/courses")
    public org.springframework.http.ResponseEntity<CourseResponse> addCourse(@PathVariable Long roomId, @Valid @RequestBody CourseRequest r, HttpServletRequest req) {

        sessions.resolve(req, roomId);
        var room = rooms.findById(roomId).orElseThrow();

        if (room.getStatus() != com.picktori.picktori.room.RoomStatus.COLLECTING)
            throw new IllegalArgumentException("고르기가 시작된 이후에는 코스를 추가할 수 없습니다.");

        if (courses.countByRoomId(roomId) >= 5)
            throw new IllegalArgumentException("코스는 최대 5개까지 추가할 수 있습니다.");

        if (courses.existsByRoomIdAndName(roomId, r.name()))
            throw new IllegalArgumentException("이미 사용 중인 코스 이름입니다.");

        Course c = courses.save(new Course(room, r.name(), r.type()));
        return org.springframework.http.ResponseEntity.status(201).body(CourseResponse.of(c, 0));
    }

    @GetMapping("/rooms/{roomId}/courses")
    public List<Course> courses(@PathVariable Long roomId) {
        return courses.findAllByRoomIdOrderByIdAsc(roomId);
    }

    @PatchMapping("/courses/{courseId}")
    public Course rename(@PathVariable Long courseId, @Valid @RequestBody RenameCourseRequest r, HttpServletRequest req) {
        Course c = courses.findById(courseId).orElseThrow();
        sessions.resolve(req, c.getRoom().getId());
        c.rename(r.name());
        return c;
    }

    @PatchMapping("/rooms/{roomId}/courses/{courseId}/name")
    public org.springframework.http.ResponseEntity<java.util.Map<String, Object>> renameByRoom(
            @PathVariable
            Long roomId,

            @PathVariable
            Long courseId,

            @Valid
            @RequestBody
            RenameCourseRequest r,

            HttpServletRequest req
    ) {

        var member = sessions.resolve(req, roomId);
        if (member.getRole() != com.picktori.picktori.member.MemberRole.HOST)
            throw new IllegalArgumentException("코스 이름은 방장만 수정할 수 있습니다.");

        var room = rooms.findById(roomId).orElseThrow();
        if (room.getStatus() != com.picktori.picktori.room.RoomStatus.COLLECTING)
            throw new IllegalArgumentException("고르기가 시작된 이후에는 코스 이름을 수정할 수 없습니다.");

        Course c = courses.findById(courseId).orElseThrow();

        if (c.getRoom().getId() != roomId)
            throw new IllegalArgumentException("코스를 찾을 수 없습니다.");

        if (courses.existsByRoomIdAndNameAndIdNot(roomId, r.name(), courseId))
            throw new IllegalArgumentException("이미 사용 중인 코스 이름입니다.");

        c.rename(r.name());
        return org.springframework.http.ResponseEntity.ok(java.util.Map.of(
                "courseId", c.getId(), "roomId", roomId, "name", c.getName()));
    }

    @DeleteMapping("/courses/{courseId}")
    public void deleteCourse(@PathVariable Long courseId, HttpServletRequest req) {
        Course c = courses.findById(courseId).orElseThrow();
        sessions.resolve(req, c.getRoom().getId());
        courses.deleteById(courseId);
    }

    @DeleteMapping("/rooms/{roomId}/courses/{courseId}")
    public org.springframework.http.ResponseEntity<Void> deleteByRoom(@PathVariable Long roomId, @PathVariable Long courseId, HttpServletRequest req) {

        var member = sessions.resolve(req, roomId);
        if (member.getRole() != com.picktori.picktori.member.MemberRole.HOST)
            throw new IllegalArgumentException("코스는 방장만 삭제할 수 있습니다.");

        var room = rooms.findById(roomId).orElseThrow();
        if (room.getStatus() != com.picktori.picktori.room.RoomStatus.COLLECTING)
            throw new IllegalArgumentException("고르기가 시작된 이후에는 코스를 삭제할 수 없습니다.");

        Course c = courses.findById(courseId).orElseThrow();

        if (c.getRoom().getId() != roomId) throw new IllegalArgumentException("코스를 찾을 수 없습니다.");

        places.deleteAllByCourseId(courseId);
        courses.delete(c);

        return org.springframework.http.ResponseEntity.noContent().build();
    }

    @PostMapping("/courses/{courseId}/places")
    public Place addPlace(@PathVariable Long courseId, @Valid @RequestBody PlaceRequest r, HttpServletRequest req) {
        Course c = courses.findById(courseId).orElseThrow();
        sessions.resolve(req, c.getRoom().getId());
        return places.save(new Place(c, r.name(), r.address()));
    }

    @PostMapping("/rooms/{roomId}/courses/{courseId}/places")
    public org.springframework.http.ResponseEntity<PlaceAddResponse> addSelectedPlace(@PathVariable Long roomId, @PathVariable Long courseId, @Valid @RequestBody PlaceAddRequest r, HttpServletRequest req) {
        var member = sessions.resolve(req, roomId);
        var room = rooms.findById(roomId).orElseThrow();

        if (room.getStatus() != com.picktori.picktori.room.RoomStatus.COLLECTING)
            throw new IllegalArgumentException("고르기가 시작된 이후에는 장소를 추가할 수 없습니다.");

        Course c = courses.findById(courseId).orElseThrow();
        if (c.getRoom().getId() != roomId)
            throw new IllegalArgumentException("코스를 찾을 수 없습니다.");

        if (places.countByCourseId(courseId) >= 10)
            throw new IllegalArgumentException("장소는 코스당 최대 10곳까지 추가할 수 있습니다.");

        if (places.existsByCourseIdAndKakaoPlaceId(courseId, r.kakaoPlaceId()))
            throw new IllegalArgumentException("이미 추가된 장소입니다.");

        KakaoPlace source = kakaoPlaces.findById(r.kakaoPlaceId()).orElseThrow(() -> new IllegalArgumentException("선택한 장소 정보를 확인할 수 없습니다."));
        Place p = places.save(new Place(c, source, r.recommendation().trim(), member));

        return org.springframework.http.ResponseEntity.status(201).body(PlaceAddResponse.of(p));
    }

    @GetMapping("/courses/{courseId}/places")
    public List<Place> places(@PathVariable Long courseId) {
        return places.findAllByCourseIdOrderByIdAsc(courseId);
    }

    @GetMapping("/rooms/{roomId}/courses/{courseId}")
    public CourseDetailResponse detail(@PathVariable Long roomId, @PathVariable Long courseId, HttpServletRequest req) {
        var member = sessions.resolve(req, roomId);
        var room = rooms.findById(roomId).orElseThrow();
        var course = courses.findById(courseId).orElseThrow();

        if (course.getRoom().getId() != roomId)
            throw new IllegalArgumentException("코스를 찾을 수 없습니다.");

        var list = places.findAllByCourseIdOrderByIdAsc(courseId);
        var ref = referencePlaces.findByRoomId(roomId).map(r -> new CourseDetailResponse.ReferencePlace(r.getKakaoPlaceId(), r.getName(), r.getLatitude(), r.getLongitude())).orElse(null);
        boolean collecting = room.getStatus() == com.picktori.picktori.room.RoomStatus.COLLECTING;
        var details = new java.util.ArrayList<CourseDetailResponse.PlaceDetail>();
        int n = 1;

        for (var p : list) {
            var author = p.getAuthor();
            details.add(new CourseDetailResponse.PlaceDetail(p.getId(), p.getKakaoPlaceId(), n++, p.getName(), p.getAddress(), p.getDong(), p.getCategory(), p.getLatitude(), p.getLongitude(), p.getMapUrl(), ref == null ? null : distanceMeters(ref.latitude(), ref.longitude(), p.getLatitude(), p.getLongitude()), p.getRecommendation(), author == null ? null : new CourseDetailResponse.Author(author.getId(), author.getNickname().substring(0, 1)), collecting && author != null && author.getId().equals(member.getId()), collecting && author != null && author.getId().equals(member.getId())));
        }

        return new CourseDetailResponse(
                roomId,
                room.getStatus(),
                course.getId(),
                course.getName(),
                course.getType(), list.size(),
                10, ref, collecting,
                collecting && list.size() < 10, details);
    }

    @PutMapping("/rooms/{roomId}/reference-place")
    public java.util.Map<String, Object> setReference(@PathVariable Long roomId, @Valid @RequestBody ReferencePlaceRequest r, HttpServletRequest req) {
        sessions.resolve(req, roomId);
        var room = rooms.findById(roomId).orElseThrow();
        if (room.getStatus() != com.picktori.picktori.room.RoomStatus.COLLECTING)
            throw new IllegalArgumentException("고르기가 시작된 이후에는 기준 장소를 설정하거나 변경할 수 없습니다.");
        var source = kakaoPlaces.findById(r.kakaoPlaceId()).orElseThrow(() -> new IllegalArgumentException("선택한 장소 정보를 확인할 수 없습니다."));
        var ref = referencePlaces.findByRoomId(roomId).orElseGet(() -> new ReferencePlace(room, source));
        ref.update(source);
        referencePlaces.save(ref);
        return java.util.Map.of("roomId", roomId, "referencePlace", java.util.Map.of("kakaoPlaceId", ref.getKakaoPlaceId(), "name", ref.getName(), "latitude", ref.getLatitude(), "longitude", ref.getLongitude()));
    }

    @DeleteMapping("/rooms/{roomId}/reference-place")
    public org.springframework.http.ResponseEntity<Void> clearReference(@PathVariable Long roomId, HttpServletRequest req) {
        sessions.resolve(req, roomId);
        var room = rooms.findById(roomId).orElseThrow();
        if (room.getStatus() != com.picktori.picktori.room.RoomStatus.COLLECTING)
            throw new IllegalArgumentException("고르기가 시작된 이후에는 기준 장소를 해제할 수 없습니다.");
        referencePlaces.findByRoomId(roomId).ifPresent(referencePlaces::delete);
        return org.springframework.http.ResponseEntity.noContent().build();
    }

    @DeleteMapping("/places/{placeId}")
    public void deletePlace(@PathVariable Long placeId, HttpServletRequest req) {
        Place p = places.findById(placeId).orElseThrow();
        sessions.resolve(req, p.getCourse().getRoom().getId());
        places.deleteById(placeId);
    }

    @DeleteMapping("/rooms/{roomId}/courses/{courseId}/places/{placeId}")
    public org.springframework.http.ResponseEntity<Void> deleteSelectedPlace(@PathVariable Long roomId, @PathVariable Long courseId, @PathVariable Long placeId, HttpServletRequest req) {
        var member = sessions.resolve(req, roomId);
        var room = rooms.findById(roomId).orElseThrow();
        if (room.getStatus() != com.picktori.picktori.room.RoomStatus.COLLECTING)
            throw new IllegalArgumentException("고르기가 시작된 이후에는 장소를 삭제할 수 없습니다.");
        var course = courses.findById(courseId).orElseThrow();
        if (course.getRoom().getId() != roomId) throw new IllegalArgumentException("코스를 찾을 수 없습니다.");
        var place = places.findById(placeId).orElseThrow();
        if (place.getCourse().getId() != courseId) throw new IllegalArgumentException("장소를 찾을 수 없습니다.");
        if (place.getAuthor() == null || !place.getAuthor().getId().equals(member.getId()))
            throw new IllegalArgumentException("장소는 추가한 참여자만 삭제할 수 있습니다.");
        places.delete(place);
        return org.springframework.http.ResponseEntity.noContent().build();
    }

    @PatchMapping("/rooms/{roomId}/courses/{courseId}/places/{placeId}/recommendation")
    public java.util.Map<String, Object> updateRecommendation(@PathVariable Long roomId, @PathVariable Long courseId, @PathVariable Long placeId, @Valid @RequestBody RecommendationRequest r, HttpServletRequest req) {
        var member = sessions.resolve(req, roomId);
        var room = rooms.findById(roomId).orElseThrow();
        if (room.getStatus() != com.picktori.picktori.room.RoomStatus.COLLECTING)
            throw new IllegalArgumentException("고르기가 시작된 이후에는 추천 한마디를 수정할 수 없습니다.");
        var course = courses.findById(courseId).orElseThrow();
        if (course.getRoom().getId() != roomId) throw new IllegalArgumentException("코스를 찾을 수 없습니다.");
        var place = places.findById(placeId).orElseThrow();
        if (place.getCourse().getId() != courseId) throw new IllegalArgumentException("장소를 찾을 수 없습니다.");
        if (place.getAuthor() == null || !place.getAuthor().getId().equals(member.getId()))
            throw new IllegalArgumentException("추천 한마디는 장소를 추가한 참여자만 수정할 수 있습니다.");
        place.updateRecommendation(r.recommendation().trim());
        return java.util.Map.of("placeId", placeId, "courseId", courseId, "recommendation", place.getRecommendation());
    }

    @GetMapping("/places/search")
    public List<Place> search(@RequestParam String keyword) {
        return places.findAll().stream().filter(p -> p.getName().contains(keyword) || (p.getAddress() != null && p.getAddress().contains(keyword))).toList();
    }

    @GetMapping("/rooms/{roomId}/places/search")
    public PlaceSearchResponse searchPlaces(@PathVariable Long roomId, @RequestParam String query, @RequestParam(required = false) Long courseId, @RequestParam(defaultValue = "1") int page, HttpServletRequest req) {
        sessions.resolve(req, roomId);
        var room = rooms.findById(roomId).orElseThrow(RoomNotFoundException::new);
        if (room.getStatus() != com.picktori.picktori.room.RoomStatus.COLLECTING)
            throw new IllegalArgumentException("고르기가 시작된 이후에는 장소를 검색할 수 없습니다.");
        if (query.isBlank() || page < 1) throw new IllegalArgumentException("검색할 장소 이름을 입력해 주세요.");
        if (courseId != null) {
            var c = courses.findById(courseId).orElseThrow(CourseNotFoundException::new);
            if (c.getRoom().getId() != roomId) throw new CourseNotFoundException();
        }
        return kakaoPlaceSearchClient.search(query, page);
    }

    @PatchMapping("/courses/{courseId}/recommendation")
    public Course recommendation(@PathVariable Long courseId, @RequestBody java.util.Map<String, String> body) {
        Course c = courses.findById(courseId).orElseThrow();
        c.updateRecommendation(body.get("recommendation"));
        return c;
    }

    @PutMapping("/places/{placeId}/base")
    public Place setBase(@PathVariable Long placeId, HttpServletRequest req) {
        Place p = places.findById(placeId).orElseThrow();
        sessions.resolve(req, p.getCourse().getRoom().getId());
        p.setBasePlace(true);
        return p;
    }

    @DeleteMapping("/places/{placeId}/base")
    public Place clearBase(@PathVariable Long placeId, HttpServletRequest req) {
        Place p = places.findById(placeId).orElseThrow();
        sessions.resolve(req, p.getCourse().getRoom().getId());
        p.setBasePlace(false);
        return p;
    }

    private static double distanceMeters(double lat1, double lon1, double lat2, double lon2) {
        double earthRadius = 6371000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return Math.round(earthRadius * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)) * 100.0) / 100.0;
    }
}
