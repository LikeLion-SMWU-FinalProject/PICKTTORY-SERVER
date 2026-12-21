package com.picktori.picktori.exception;

public class CourseNotFoundException extends RuntimeException {
    public CourseNotFoundException() {
        super("코스를 찾을 수 없습니다.");
    }
}
