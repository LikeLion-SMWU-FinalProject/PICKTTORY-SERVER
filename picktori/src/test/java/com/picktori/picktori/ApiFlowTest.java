package com.picktori.picktori;

import com.picktori.picktori.course.KakaoPlace;
import com.picktori.picktori.course.KakaoPlaceRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest
class ApiFlowTest {
    @Autowired WebApplicationContext context;
    @Autowired KakaoPlaceRepository kakao;
    MockMvc mvc;
    final JsonMapper mapper = new JsonMapper();
    String room;
    Cookie host, guest;

    @BeforeEach
    void setup() throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        for (int i = 1; i <= 2; i++)
            kakao.save(new KakaoPlace("k"+i, "shop"+i, "Seoul", "dong", "food", 35+i, 127, "https://map/"+i));
        openRoom();
    }

    JsonNode send(MockHttpServletRequestBuilder req, int expected) throws Exception {
        var response = mvc.perform(req.contentType("application/json")).andReturn().getResponse();
        String body = response.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(expected, response.getStatus(), body);
        return mapper.readTree(body);
    }

    Cookie cookie(String header) {
        String[] parts = header.split(";")[0].split("=", 2);
        return new Cookie(parts[0], parts[1]);
    }

    void openRoom() throws Exception {
        var created = mvc.perform(post("/api/rooms").contentType("application/json").content("""
                {"name":"meeting","nickname":"host","password":"0012"}
                """)).andReturn().getResponse();
        assertEquals(201, created.getStatus());
        var json = mapper.readTree(created.getContentAsString());
        room = "/api/rooms/" + json.get("roomId").asLong();
        host = cookie(created.getHeader("Set-Cookie"));
        var joined = mvc.perform(post("/api/rooms/invitations/"+json.get("inviteCode").asText()+"/join")
                .contentType("application/json").content("""
                {"nickname":"guest","password":"1234"}
                """)).andReturn().getResponse();
        assertEquals(200, joined.getStatus());
        guest = cookie(joined.getHeader("Set-Cookie"));
    }

    record Course(long id, long first, long second) {
        String method(String method) {
            return "{\"courseId\":"+id+",\"method\":\""+method+"\"}";
        }
        String vote(long place) {
            return "{\"courseId\":"+id+",\"placeIds\":["+place+"]}";
        }
    }

    Course course(String name) throws Exception {
        long id = send(post(room+"/courses").cookie(host)
                .content("{\"name\":\""+name+"\",\"type\":\"CAFE\"}"), 201).get("courseId").asLong();
        long[] ids = new long[2];
        for (int i=0; i<2; i++)
            ids[i] = send(post(room+"/courses/"+id+"/places").cookie(host)
                    .content("{\"kakaoPlaceId\":\"k"+(i+1)+"\",\"recommendation\":\"nice\"}"), 201)
                    .get("placeId").asLong();
        return new Course(id, ids[0], ids[1]);
    }

    JsonNode start(int expected, String... methods) throws Exception {
        return send(post(room+"/picking/start").cookie(host)
                .content("{\"courseMethods\":["+String.join(",", methods)+"]}"), expected);
    }

    JsonNode vote(Cookie who, int expected, String... votes) throws Exception {
        return send(put(room+"/votes/me").cookie(who)
                .content("{\"votes\":["+String.join(",", votes)+"]}"), expected);
    }

    @Test void mixedDecisionAndPublicMap() throws Exception {
        var a = course("a");
        var b = course("b");
        start(200, a.method("VOTE"), b.method("ROULETTE"));
        start(400, a.method("VOTE"), b.method("ROULETTE"));
        assertEquals(1, send(get(room+"/votes/me").cookie(host),200).get("votingCourses").size());
        assertEquals("ROULETTE", send(get(room+"/picking").cookie(host),200).at("/courses/1/decisionMethod").asText());
        vote(host,400,a.vote(a.first),b.vote(b.first));
        vote(host,200,a.vote(a.first));
        vote(host,200,a.vote(a.second));
        vote(host,200,a.vote(a.second));
        assertEquals("COMPLETED",vote(guest,200,a.vote(a.second)).get("status").asText());
        var result = send(get(room+"/result").cookie(guest),200);
        assertEquals(a.second,result.at("/courses/0/selectedPlace/placeId").asLong());
        String url = send(post(room+"/result/share-link").cookie(host),200).get("shareUrl").asText();
        var shared = send(get("/api/shared-results/"+url.substring(url.lastIndexOf('/')+1)),200);
        assertEquals("shop2",shared.at("/courses/0/selectedPlace/name").asText());
        assertEquals(37,shared.at("/courses/0/selectedPlace/latitude").asDouble());
        assertEquals("https://map/2",shared.at("/courses/0/selectedPlace/mapUrl").asText());
        assertFalse(shared.has("me"));
    }

    @Test void countsAreLocalAndCloseRequiresAVote() throws Exception {
        var a = course("a");
        start(200,a.method("VOTE"));
        vote(host,200,a.vote(a.first));
        openRoom();
        var b = course("b");
        var c = course("c");
        start(200,b.method("VOTE"),c.method("VOTE"));
        assertEquals(0,send(get(room+"/picking").cookie(host),200).get("submittedCount").asInt());
        send(post(room+"/picking/close").cookie(host),400);
        vote(host,400,b.vote(b.first));
        vote(host,400,b.vote(b.first),c.vote(b.second));
        assertEquals("PICKING",vote(host,200,b.vote(b.first),c.vote(c.second)).get("status").asText());
        send(post(room+"/picking/close").cookie(guest),403);
        send(post(room+"/picking/close").cookie(host),200);
        assertEquals(1,send(get(room+"/picking/results").cookie(host),200).get("submittedCount").asInt());
    }

    @Test void courseErrorsAndRename() throws Exception {
        var a = course("a");
        String body = "{\"name\":\"a\",\"type\":\"CAFE\"}";
        assertEquals("UNAUTHENTICATED",send(post(room+"/courses").content(body),401).get("code").asText());
        assertEquals("COURSE_NAME_DUPLICATED",send(post(room+"/courses").cookie(host).content(body),409).get("code").asText());
        String path = room+"/courses/"+a.id;
        send(patch(path+"/name").cookie(guest).content("{\"name\":\"b\"}"),403);
        send(patch(path+"/name").cookie(host).content("{\"name\":\"b\"}"),200);
        assertTrue(send(get(path).cookie(host),200).toString().contains("\"b\""));
        mvc.perform(delete(path).cookie(host)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNoContent());
    }

    @Test void tiedWinnerIsStableAndSinglePlaceIsAutomatic() throws Exception {
        var a = course("vote");
        var b = course("auto");
        mvc.perform(delete(room+"/courses/"+b.id+"/places/"+b.second).cookie(host))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNoContent());
        start(200,a.method("VOTE"));
        vote(host,200,a.vote(a.first));
        vote(guest,200,a.vote(a.second));
        var results = send(get(room+"/picking/results").cookie(host),200);
        assertEquals("VOTE_TIE_ROULETTE", results.at("/courses/0/confirmationReason").asText());
        assertEquals(2, results.at("/courses/0/rouletteCandidatePlaceIds").size());
        assertEquals(b.first, results.at("/courses/1/selectedPlaceId").asLong());
        send(post(room+"/picking/close").cookie(host),200);
        assertEquals(results,send(get(room+"/picking/results").cookie(guest),200));
    }
}
