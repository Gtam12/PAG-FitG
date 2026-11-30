package com.fitg.nutrition.controller;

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

import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public class FoodEntryControllerTest {

    @Autowired
    MockMvc mvc;

    private ResultActions putEntry(String token, String id, String json) throws Exception {
        return mvc.perform(put("/api/food-entries/{id}", id)
                .header("Authorization", TestAuth.bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
        );
    }

    private ResultActions postEntry(String token, String json) throws Exception {
        return mvc.perform(post("/api/food-entries")
                .header("Authorization", TestAuth.bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private String createEntry(String token, String eatenAt) throws Exception {
        String body = postEntry(token, """
            {"eatenAt":"%s","mealType":"LUNCH","name":"Rice","calories":300}
            """.formatted(eatenAt))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions listForDate(String token, String date) throws Exception {
        return mvc.perform(get("/api/food-entries")
                .param("date", date)
                .header("Authorization", TestAuth.bearer(token)));
    }

    @Test
    void create_validEntry_returns201() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        // servings omitted on purpose: the service should default it to 1
        String response = postEntry(token, """
                {"eatenAt":"2026-11-30T05:50:00Z","mealType":"BREAKFAST","name":"Ragi Koozh",
                 "servingDesc":"450 g","calories":500,"proteinG":9,"carbsG":100,"fatG":20}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.servings").value(1))
                .andReturn().getResponse().getContentAsString();

        String id = JsonPath.read(response, "$.id");
        UUID.fromString(id);

        listForDate(token, "2026-11-30").andExpect(jsonPath("$[0].id").value(id));
    }

    @Test
    void create_invalidMealType_returns400() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        postEntry(token, """
                {"eatenAt":"2026-11-30T05:50:00Z","mealType":"SUPPER","name":"Ragi Koozh","calories":500}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.mealType").exists());
    }

    @Test
    void list_returnsOnlyMyEntries() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        String token2 = TestAuth.registerAndGetToken(mvc);
        createEntry(token, "2026-11-30T05:50:00Z");

        listForDate(token, "2026-11-30").andExpect(jsonPath("$.length()").value(1));   // control: A sees it
        listForDate(token2, "2026-11-30").andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void update_changesFields() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        String id = createEntry(token, "2026-11-30T08:00:00Z");

        // PUT replaces the whole entry, so every required field is sent
        putEntry(token, id, """
                {"eatenAt":"2026-11-30T08:00:00Z","mealType":"DINNER","name":"Brown rice","calories":450}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.calories").value(450));

        // prove the write was saved, not just echoed back
        listForDate(token, "2026-11-30")
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].calories").value(450))
                .andExpect(jsonPath("$[0].mealType").value("DINNER"))
                .andExpect(jsonPath("$[0].name").value("Brown rice"));
    }

    @Test
    void delete_returns204_thenGone() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        String id = createEntry(token, "2026-11-30T08:00:00Z");
        listForDate(token, "2026-11-30").andExpect(jsonPath("$.length()").value(1));   // control: it exists

        mvc.perform(delete("/api/food-entries/{id}", id)
                        .header("Authorization", TestAuth.bearer(token)))
                .andExpect(status().isNoContent());

        listForDate(token, "2026-11-30").andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void withoutToken_returns401() throws Exception {
        mvc.perform(get("/api/food-entries").param("date", "2026-11-30"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void create_missingMealType_returns400() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        postEntry(token, """
            {"eatenAt":"2026-11-30T05:50:00Z","name":"Ragi Koozh","calories":500}
            """).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.mealType").exists());
    }

    @Test
    void list_usesUserTimezone() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        mvc.perform(patch("/api/me")
                        .header("Authorization", TestAuth.bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"timezone":"Asia/Kolkata"}
                        """))
                .andExpect(status().isOk());          // assert the Arrange step worked
        createEntry(token, "2026-11-29T19:00:00Z");   // 00:30 on Nov 30 in Kolkata (UTC+5:30)

        listForDate(token, "2026-11-30").andExpect(jsonPath("$.length()").value(1));
        listForDate(token, "2026-11-29").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void update_otherUsersEntry_returns404() throws Exception {
        String token = TestAuth.registerAndGetToken(mvc);
        String token2 = TestAuth.registerAndGetToken(mvc);
        String id1 = createEntry(token, "2026-11-30T05:50:00Z");   // calories 300

        putEntry(token2, id1, """
                {"eatenAt":"2026-11-30T05:50:00Z","mealType":"LUNCH","name":"Hacked","calories":900}
                """).andExpect(status().isNotFound());

        // control: A's entry is untouched
        listForDate(token, "2026-11-30")
                .andExpect(jsonPath("$[0].calories").value(300))
                .andExpect(jsonPath("$[0].name").value("Rice"));
    }

}
