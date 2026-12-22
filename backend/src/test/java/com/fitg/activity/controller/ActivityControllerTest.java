package com.fitg.activity.controller;

import com.fitg.TestcontainersConfiguration;
import com.fitg.support.TestAuth;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public class ActivityControllerTest {

    @Autowired
    MockMvc mvc;

    // ---------- helpers ----------

    private ResultActions postActivity(String token, String json) throws Exception {
        return mvc.perform(post("/api/activities")
                .header("Authorization", TestAuth.bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private String createActivity(String token, String startedAt) throws Exception {
        String body = postActivity(token, """
                {"type":"RUN","name":"Morning run","startedAt":"%s","durationInSeconds":1800}
                """.formatted(startedAt))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions list(String token, String from, String to) throws Exception {
        return mvc.perform(get("/api/activities")
                .param("from", from)
                .param("to", to)
                .header("Authorization", TestAuth.bearer(token)));
    }

    // ---------- create ----------

    @Test
    void create_valid_returns201WithManualSource() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        postActivity(token, """
                {"type":"RIDE","name":"Evening ride","startedAt":"2026-12-01T12:00:00Z",
                 "durationInSeconds":3600,"distanceInMeters":25000.5,"activeCalories":600,"averageHeartRate":140}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.source").value("MANUAL"))
                .andExpect(jsonPath("$.type").value("RIDE"))
                .andExpect(jsonPath("$.distanceInMeters").value(25000.5));
    }

    @Test
    void create_clientCannotChooseSource() throws Exception {
        // source is server-owned: a client sending STRAVA must still get MANUAL
        String token = TestAuth.registerAndGetToken(mvc);
        postActivity(token, """
                {"type":"RUN","startedAt":"2026-12-01T12:00:00Z","durationInSeconds":600,"source":"STRAVA"}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.source").value("MANUAL"));
    }

    @Test
    void create_blankName_defaultsToTypeDisplayName() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        postActivity(token, """
                {"type":"STRENGTH","name":"   ","startedAt":"2026-12-01T12:00:00Z","durationInSeconds":2400}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Strength training"));
    }

    @Test
    void create_missingName_defaultsToTypeDisplayName() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        postActivity(token, """
                {"type":"HIIT","startedAt":"2026-12-01T12:00:00Z","durationInSeconds":900}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("HIIT"));
    }

    @Test
    void create_missingDuration_returns400() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        postActivity(token, """
                {"type":"RUN","startedAt":"2026-12-01T12:00:00Z"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.durationInSeconds").exists());
    }

    @Test
    void create_invalidType_returns400() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        postActivity(token, """
                {"type":"PARKOUR","startedAt":"2026-12-01T12:00:00Z","durationInSeconds":600}
                """)
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_heartRateOutOfRange_returns400() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        postActivity(token, """
                {"type":"RUN","startedAt":"2026-12-01T12:00:00Z","durationInSeconds":600,"averageHeartRate":300}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.averageHeartRate").exists());
    }

    // ---------- list ----------

    @Test
    void list_toIsInclusive() throws Exception {
        // default zone is UTC for a new user; an activity late on the `to` day must be included
        String token = TestAuth.registerAndGetToken(mvc);
        createActivity(token, "2026-12-05T23:30:00Z");

        list(token, "2026-12-01", "2026-12-05")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        list(token, "2026-12-01", "2026-12-04")
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void list_toBeforeFrom_returns400() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        list(token, "2026-12-10", "2026-12-01")
                .andExpect(status().isBadRequest());
    }

    @Test
    void list_missingFrom_returns400() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        mvc.perform(get("/api/activities")
                        .param("to", "2026-12-01")
                        .header("Authorization", TestAuth.bearer(token)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void list_rangeOf92Days_ok_and93Days_returns400() throws Exception{
        String token = TestAuth.registerAndGetToken(mvc);
        list(token, "2026-09-22", "2026-12-22").andExpect(status().isOk());
        list(token, "2026-09-21", "2026-12-22").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Range can be at most 92 days"));
    }

    @Test
    void list_returnsOnlyMyActivities() throws Exception {
        String tokenA = TestAuth.registerAndGetToken(mvc);
        String tokenB = TestAuth.registerAndGetToken(mvc);

       String id =  createActivity(tokenA, "2026-12-01T06:00:00Z");
        list(tokenA, "2026-12-01", "2026-12-01").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(put("/api/activities/{id}", id).
                        contentType(MediaType.APPLICATION_JSON).
                    header("Authorization", TestAuth.bearer(tokenB))
                .content("""
                                {"type":"SWIM","name":"Cool-down swim","startedAt":"2026-12-01T06:00:00Z","durationInSeconds":1200}
                                """)).
                andExpect(status().isNotFound());

        mvc.perform(delete("/api/activities/{id}", id).
                header("Authorization", TestAuth.bearer(tokenB))).andExpect(status().isNotFound());
        list(tokenA, "2026-12-01", "2026-12-01")
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("RUN"));
        list(tokenB, "2026-12-01", "2026-12-01").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

    }

    // ---------- update / delete ----------

    @Test
    void update_changesFields_andPersists() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        String id = createActivity(token, "2026-12-01T06:00:00Z");

        mvc.perform(put("/api/activities/{id}", id)
                        .header("Authorization", TestAuth.bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"WALK","name":"Cool-down walk","startedAt":"2026-12-01T06:00:00Z","durationInSeconds":1200}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.source").value("MANUAL"));

        // prove it was saved, not just echoed
        list(token, "2026-12-01", "2026-12-01")
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("WALK"))
                .andExpect(jsonPath("$[0].durationInSeconds").value(1200));
    }

    @Test
    void delete_returns204_thenGone() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        String id = createActivity(token, "2026-12-01T06:00:00Z");
        list(token, "2026-12-01", "2026-12-01").andExpect(jsonPath("$.length()").value(1));   // control

        mvc.perform(delete("/api/activities/{id}", id)
                        .header("Authorization", TestAuth.bearer(token)))
                .andExpect(status().isNoContent());

        list(token, "2026-12-01", "2026-12-01").andExpect(jsonPath("$").isEmpty());
    }

    // ---------- auth + catalog ----------

    @Test
    void withoutToken_returns401() throws Exception {
        mvc.perform(get("/api/activities").param("from", "2026-12-01").param("to", "2026-12-01"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/activity-types"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void activityTypes_returnsFullCatalogWithDisplayNames() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        mvc.perform(get("/api/activity-types")
                        .header("Authorization", TestAuth.bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(12))
                .andExpect(jsonPath("$[?(@.code=='STRENGTH')].displayName").value("Strength training"))
                .andExpect(jsonPath("$[0].code").value("RUN"));
    }
}
