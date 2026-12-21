package com.picktori.picktori.common.exception;

public class CourseNotFoundException extends RuntimeException {
    public CourseNotFoundException() {
        super("코스를 찾을 수 없습니다.");
    }
}
