package com.fitg.support;


import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.UUID;

import static org.springframework.mock.http.server.reactive.MockServerHttpRequest.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public final class TestAuth {


    private TestAuth() {}
    public static String uniqueEmail() { return "u" + UUID.randomUUID() + "@ex.com";}
    public static String bearer(String token)  { return "Bearer "+token ;}
    public static String registerAndGetToken(MockMvc mvc) throws  Exception{
        String response =  mvc.perform(MockMvcRequestBuilders.post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","displayName":"Test"}
                        """.formatted(uniqueEmail(), "password123"))
        ).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }

}
