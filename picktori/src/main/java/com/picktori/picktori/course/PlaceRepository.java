package com.picktori.picktori.course;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlaceRepository extends JpaRepository<Place, Long> {
    List<Place> findAllByCourseIdOrderByIdAsc(Long courseId);

    long countByCourseId(Long courseId);

    void deleteAllByCourseId(Long courseId);

    boolean existsByCourseIdAndKakaoPlaceId(Long courseId, String kakaoPlaceId);
}
