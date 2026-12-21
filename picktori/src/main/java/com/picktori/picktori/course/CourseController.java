package com.picktori.picktori.course;
import com.picktori.picktori.course.dto.*;
import com.picktori.picktori.room.RoomRepository;
import com.picktori.picktori.auth.MemberSessionResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class CourseController {
 private final CourseRepository courses; private final PlaceRepository places; private final RoomRepository rooms; private final MemberSessionResolver sessions;
 @PostMapping("/rooms/{roomId}/courses") public org.springframework.http.ResponseEntity<CourseResponse> addCourse(@PathVariable Long roomId,@Valid @RequestBody CourseRequest r,HttpServletRequest req){sessions.resolve(req,roomId);var room=rooms.findById(roomId).orElseThrow();if(room.getStatus()!=com.picktori.picktori.room.RoomStatus.COLLECTING)throw new IllegalArgumentException("고르기가 시작된 이후에는 코스를 추가할 수 없습니다.");if(courses.countByRoomId(roomId)>=5)throw new IllegalArgumentException("코스는 최대 5개까지 추가할 수 있습니다.");if(courses.existsByRoomIdAndName(roomId,r.name()))throw new IllegalArgumentException("이미 사용 중인 코스 이름입니다.");Course c=courses.save(new Course(room,r.name(),r.type()));return org.springframework.http.ResponseEntity.status(201).body(CourseResponse.of(c,0));}
 @GetMapping("/rooms/{roomId}/courses") public List<Course> courses(@PathVariable Long roomId){return courses.findAllByRoomIdOrderByIdAsc(roomId);}
 @PatchMapping("/courses/{courseId}") public Course rename(@PathVariable Long courseId,@Valid @RequestBody RenameCourseRequest r,HttpServletRequest req){Course c=courses.findById(courseId).orElseThrow();sessions.resolve(req,c.getRoom().getId());c.rename(r.name());return c;}
 @PatchMapping("/rooms/{roomId}/courses/{courseId}/name") public org.springframework.http.ResponseEntity<java.util.Map<String,Object>> renameByRoom(@PathVariable Long roomId,@PathVariable Long courseId,@Valid @RequestBody RenameCourseRequest r,HttpServletRequest req){var member=sessions.resolve(req,roomId);if(member.getRole()!=com.picktori.picktori.member.MemberRole.HOST)throw new IllegalArgumentException("코스 이름은 방장만 수정할 수 있습니다.");var room=rooms.findById(roomId).orElseThrow();if(room.getStatus()!=com.picktori.picktori.room.RoomStatus.COLLECTING)throw new IllegalArgumentException("고르기가 시작된 이후에는 코스 이름을 수정할 수 없습니다.");Course c=courses.findById(courseId).orElseThrow();if(c.getRoom().getId()!=roomId)throw new IllegalArgumentException("코스를 찾을 수 없습니다.");if(courses.existsByRoomIdAndNameAndIdNot(roomId,r.name(),courseId))throw new IllegalArgumentException("이미 사용 중인 코스 이름입니다.");c.rename(r.name());return org.springframework.http.ResponseEntity.ok(java.util.Map.of("courseId",c.getId(),"roomId",roomId,"name",c.getName()));}
 @DeleteMapping("/courses/{courseId}") public void deleteCourse(@PathVariable Long courseId,HttpServletRequest req){Course c=courses.findById(courseId).orElseThrow();sessions.resolve(req,c.getRoom().getId());courses.deleteById(courseId);}
 @PostMapping("/courses/{courseId}/places") public Place addPlace(@PathVariable Long courseId,@Valid @RequestBody PlaceRequest r,HttpServletRequest req){Course c=courses.findById(courseId).orElseThrow();sessions.resolve(req,c.getRoom().getId());return places.save(new Place(c,r.name(),r.address()));}
 @GetMapping("/courses/{courseId}/places") public List<Place> places(@PathVariable Long courseId){return places.findAllByCourseIdOrderByIdAsc(courseId);}
 @DeleteMapping("/places/{placeId}") public void deletePlace(@PathVariable Long placeId,HttpServletRequest req){Place p=places.findById(placeId).orElseThrow();sessions.resolve(req,p.getCourse().getRoom().getId());places.deleteById(placeId);}
 @GetMapping("/places/search") public List<Place> search(@RequestParam String keyword){return places.findAll().stream().filter(p->p.getName().contains(keyword)||(p.getAddress()!=null&&p.getAddress().contains(keyword))).toList();}
 @PatchMapping("/courses/{courseId}/recommendation") public Course recommendation(@PathVariable Long courseId,@RequestBody java.util.Map<String,String> body){Course c=courses.findById(courseId).orElseThrow();c.updateRecommendation(body.get("recommendation"));return c;}
 @PutMapping("/places/{placeId}/base") public Place setBase(@PathVariable Long placeId,HttpServletRequest req){Place p=places.findById(placeId).orElseThrow();sessions.resolve(req,p.getCourse().getRoom().getId());p.setBasePlace(true);return p;}
 @DeleteMapping("/places/{placeId}/base") public Place clearBase(@PathVariable Long placeId,HttpServletRequest req){Place p=places.findById(placeId).orElseThrow();sessions.resolve(req,p.getCourse().getRoom().getId());p.setBasePlace(false);return p;}
}
