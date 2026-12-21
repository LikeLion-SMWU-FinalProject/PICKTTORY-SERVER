package com.picktori.picktori.course;

import tools.jackson.databind.JsonNode;
import com.picktori.picktori.course.dto.PlaceSearchResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;

@Component
@RequiredArgsConstructor
public class KakaoPlaceSearchClient {
    private final KakaoPlaceRepository kakaoPlaces;
    @Value("${kakao.rest-api-key:}")
    private String apiKey;

    public PlaceSearchResponse search(String query, int page) {
        if (apiKey == null || apiKey.isBlank()) return new PlaceSearchResponse(java.util.List.of(), page, false);
        JsonNode body = RestClient.create("https://dapi.kakao.com").get()
                .uri(uri -> uri.path("/v2/local/search/keyword.json").queryParam("query", query).queryParam("page", page).build())
                .header(HttpHeaders.AUTHORIZATION, "KakaoAK " + apiKey).retrieve().body(JsonNode.class);
        var results = new ArrayList<PlaceSearchResponse.Result>();
        body.path("documents").forEach(node -> {
            String id = node.path("id").asText();
            String name = node.path("place_name").asText();
            String address = node.path("address_name").asText();
            String dong = node.path("road_address_name").asText(null);
            String category = node.path("category_name").asText();
            double lat = node.path("y").asDouble();
            double lon = node.path("x").asDouble();
            String url = node.path("place_url").asText();
            results.add(new PlaceSearchResponse.Result(id, name, address, dong, category, lat, lon, url, false));
            kakaoPlaces.save(new KakaoPlace(id, name, address, dong, category, lat, lon, url));
        });
        return new PlaceSearchResponse(results, page, body.path("meta").path("is_end").asBoolean(true) == false);
    }
}
