package com.picktori.picktori.result;

import java.time.LocalDate;
import java.util.List;

public record SharedResultResponse(String name, LocalDate meetingDate, String region, List<Course> courses) {
    public record Course(String name, String type, int displayOrder, SelectedPlace selectedPlace) {
    }

    public record SelectedPlace(String name, String address, String dong, String category, double latitude,
                                double longitude, String mapUrl) {
    }
}
