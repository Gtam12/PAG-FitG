package com.fitg.user.controller;

import com.fitg.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)

public class MeControllerTest {

    @Autowired
    MockMvc mvc;

    private static String uniqueEmail() {
        return "u" + UUID.randomUUID() + "@example.com";
    }


    private ResultActions register(String email, String password) throws Exception{

        return mvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","displayName":"Test"}
                        """.formatted(email, password))
        );
    }

    private String registerAndGetToken(String email) throws Exception {
        String response = register(email, "password123")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");

    }

    private ResultActions patchMe(String token, String json) throws Exception {
        return mvc.perform(patch("/api/me")
                .header("Authorization", "Bearer "+token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
        );
    }



    @Test
    void patch_validFields_areSaved() throws Exception {

        String token = registerAndGetToken(uniqueEmail());

        patchMe(token, """
                {"timezone": "Asia/Kolkata", "dailyCalorieGoal": 2400}
                """).andDo(print()).andExpect(status().isOk());

        mvc.perform(get("/api/me").header("Authorization","Bearer "+token)
        ).andExpect(jsonPath("$.timezone").value("Asia/Kolkata"))
                .andExpect(jsonPath("$.dailyCalorieGoal").value(2400));
    }

    @Test
    void patch_onlyGoal_leavesOtherFieldsUnchanged() throws Exception {

        String token = registerAndGetToken(uniqueEmail());

        patchMe(token, """
                {"dailyCalorieGoal": 1800}
                """).andDo(print()).andExpect(status().isOk());

        mvc.perform(get("/api/me").header("Authorization", "Bearer "+token)).
                andExpect(jsonPath("$.dailyCalorieGoal").value(1800))
                .andExpect(jsonPath("$.timezone").value("UTC"));
    }

    @Test
    void patch_displayName_isTrimmed() throws Exception{
        String token = registerAndGetToken(uniqueEmail());

        patchMe(token, """
                {"displayName": "Gowtham "}
                """).andDo(print()).andExpect(status().isOk());


        mvc.perform(get("/api/me").header("Authorization", "Bearer "+token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Gowtham"));

    }

    @Test
    void patch_blankDisplayName_returns400WithFieldError() throws Exception {
        String token = registerAndGetToken(uniqueEmail());

        patchMe(token, """
                {"displayName": " "}
                """).andDo(print())
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.displayName").exists());

    }

    @Test
    void patch_offsetTimezone_returns400() throws Exception {
        String token = registerAndGetToken(uniqueEmail());

        patchMe(token, """
                {"timezone":"+05:30"}
                """).andDo(print())
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.timezone").exists());
    }

    @Test
    void patch_withoutToken_returns401() throws Exception {
        mvc.perform(patch("/api/me")).andExpect(status().isUnauthorized());
    }



}
