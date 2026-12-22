package com.picktori.picktori.course;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class KakaoSearchTest {
    @Test void localMatchesFirstWithoutHidingOtherPlaces() {
        var client = new KakaoPlaceSearchClient(mock(KakaoPlaceRepository.class));
        var body = new JsonMapper().readTree("""
            {"meta":{"is_end":false},"documents":[
              {"id":"1","place_name":"Cafe","address_name":"부산"},
              {"id":"2","place_name":"Cafe","address_name":"서울"}
            ]}
            """);
        var result = client.parse(body, 1, "서울", Set.of("2"));
        assertEquals(2, result.places().size());
        assertEquals("2", result.places().getFirst().kakaoPlaceId());
        assertTrue(result.places().getFirst().alreadyAdded());
        assertFalse(result.places().getLast().alreadyAdded());
        assertTrue(result.hasNext());
    }
}
