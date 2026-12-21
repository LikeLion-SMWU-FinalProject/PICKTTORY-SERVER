package com.picktori.picktori.result;

import java.time.LocalDate;

public record ShareLinkResponse(Long roomId, String shareUrl, ShareInfo shareInfo) {
    public record ShareInfo(String name, LocalDate meetingDate, String region, long confirmedPlaceCount) {
    }
}
