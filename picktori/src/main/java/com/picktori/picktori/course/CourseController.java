package com.picktori.picktori.course;
import com.picktori.picktori.course.dto.*;
import com.picktori.picktori.room.RoomRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class CourseController {
 private final CourseRepository courses; private final PlaceRepository places; private final RoomRepository rooms;
 @PostMapping("/rooms/{roomId}/courses") public Course addCourse(@PathVariable Long roomId,@Valid @RequestBody CourseRequest r){return courses.save(new Course(rooms.findById(roomId).orElseThrow(),r.name()));}
 @GetMapping("/rooms/{roomId}/courses") public List<Course> courses(@PathVariable Long roomId){return courses.findAllByRoomIdOrderByIdAsc(roomId);}
 @PatchMapping("/courses/{courseId}") public Course rename(@PathVariable Long courseId,@Valid @RequestBody CourseRequest r){Course c=courses.findById(courseId).orElseThrow();c.rename(r.name());return c;}
 @DeleteMapping("/courses/{courseId}") public void deleteCourse(@PathVariable Long courseId){courses.deleteById(courseId);}
 @PostMapping("/courses/{courseId}/places") public Place addPlace(@PathVariable Long courseId,@Valid @RequestBody PlaceRequest r){return places.save(new Place(courses.findById(courseId).orElseThrow(),r.name(),r.address()));}
 @GetMapping("/courses/{courseId}/places") public List<Place> places(@PathVariable Long courseId){return places.findAllByCourseIdOrderByIdAsc(courseId);}
 @DeleteMapping("/places/{placeId}") public void deletePlace(@PathVariable Long placeId){places.deleteById(placeId);}
}
