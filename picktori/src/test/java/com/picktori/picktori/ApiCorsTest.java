package com.picktori.picktori;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class ApiCorsTest {
    private MockMvc mvc;

    @BeforeEach
    void setup(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void allowBothFrontendOrigins() throws Exception {
        for (String origin : new String[]{"http://localhost:3000", "https://pickttory.vercel.app"}) {
            mvc.perform(options("/api/rooms/1/name").header("Origin", origin)
                    .header("Access-Control-Request-Method", "PATCH")
                    .header("Access-Control-Request-Headers", "content-type"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", origin))
                    .andExpect(header().string("Access-Control-Allow-Credentials", "true"))
                    .andExpect(header().string("Access-Control-Allow-Methods", containsString("PATCH")));
        }
    }

    @Test
    void rejectOtherOrigins() throws Exception {
        mvc.perform(post("/api/rooms").header("Origin", "https://other.vercel.app"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void issueSecureCrossSiteCookie() throws Exception {
        mvc.perform(post("/api/rooms").header("Origin", "https://pickttory.vercel.app")
                .contentType("application/json").content("""
                    {"name":"meeting","nickname":"host","password":"0012"}
                    """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"))
                .andExpect(header().string("Set-Cookie", containsString("SameSite=None")))
                .andExpect(header().string("Set-Cookie", containsString("Secure")))
                .andExpect(header().string("Set-Cookie", containsString("HttpOnly")));
    }
}
