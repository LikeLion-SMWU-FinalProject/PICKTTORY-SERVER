package com.picktori.picktori.course;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
    private final ObjectMapper mapper;
    @Value("${kakao.rest-api-key:}") private String apiKey;

    public PlaceSearchResponse search(String query, int page) {
        if (apiKey == null || apiKey.isBlank()) return new PlaceSearchResponse(java.util.List.of(), page, false);
        JsonNode body = RestClient.create("https://dapi.kakao.com").get()
                .uri(uri -> uri.path("/v2/local/search/keyword.json").queryParam("query", query).queryParam("page", page).build())
                .header(HttpHeaders.AUTHORIZATION, "KakaoAK " + apiKey).retrieve().body(JsonNode.class);
        var results = new ArrayList<PlaceSearchResponse.Result>();
        body.path("documents").forEach(node -> results.add(new PlaceSearchResponse.Result(node.path("id").asText(),node.path("place_name").asText(),node.path("address_name").asText(),node.path("road_address_name").asText(null),node.path("category_name").asText(),node.path("y").asDouble(),node.path("x").asDouble(),node.path("place_url").asText(),false)));
        return new PlaceSearchResponse(results, page, body.path("meta").path("is_end").asBoolean(true) == false);
    }
}
