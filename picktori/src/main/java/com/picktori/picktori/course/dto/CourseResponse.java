package com.picktori.picktori.course.dto;

import com.picktori.picktori.course.*;

public record CourseResponse(
        Long courseId,
        Long roomId,
        String name,
        CourseType type,
        int displayOrder,
        long placeCount) {

    public static CourseResponse of(Course c, long count) {

        return new CourseResponse(
                c.getId(),
                c.getRoom().getId(),
                c.getName(),
                c.getType(),
                c.getId().intValue(),
                count
        );
    }
}
