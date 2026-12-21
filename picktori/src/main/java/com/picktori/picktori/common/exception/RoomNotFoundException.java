package com.picktori.picktori.common.exception;
public class RoomNotFoundException extends RuntimeException {
    public RoomNotFoundException() { super("약속방을 찾을 수 없습니다."); }
}
