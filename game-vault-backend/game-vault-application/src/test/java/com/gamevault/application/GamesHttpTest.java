package com.gamevault.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class GamesHttpTest {
    private static final String DIGITAL = """
            {
              "title": "Hades",
              "platformId": "714ef6d3-d26f-4a2f-9013-b9a409370bf5",
              "region": "REGION_FREE",
              "format": "DIGITAL",
              "status": "BACKLOG",
              "acquisition": {"type": "GIFTED"}
            }
            """;

    private MockMvc mvc;

    @BeforeEach
    void configureMvc(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @ParameterizedTest
    @CsvSource({"page,-1", "size,0", "size,101", "sort,nope"})
    void shouldReportInvalidQueryParameter(String name, String value) throws Exception {
        mvc.perform(get("/games").param(name, value))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors." + name).exists());
    }

    @Test
    void shouldReportAcquisitionErrorsByField() throws Exception {
        String body = DIGITAL.replace("\"type\": \"GIFTED\"", """
                "type": "PURCHASED",
                "acquiredAt": "2999-01-01",
                "price": {"amount": 1.234, "currency": "ZZZ"}
                """);
        mvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['acquisition.acquiredAt']").exists())
                .andExpect(jsonPath("$.errors['acquisition.price.amount']").exists())
                .andExpect(jsonPath("$.errors['acquisition.price.currency']").exists());
    }

    @ParameterizedTest
    @CsvSource({"title", "edition"})
    void shouldRejectUnicodeWhitespace(String field) throws Exception {
        String body = DIGITAL.replace("\"Hades\"", "title".equals(field)
                ? "\"\u2003\"" : "\"Hades\", \"edition\": \"\u2003\"");
        mvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors." + field).exists());
        mvc.perform(put("/games/e89ea45b-904f-44ed-8d1d-5a5d691d348a")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors." + field).exists());
    }

    @Test
    void shouldAcceptIsoDateAndUppercaseUuid() throws Exception {
        String body = DIGITAL.replace("714ef6d3-d26f-4a2f-9013-b9a409370bf5", "714EF6D3-D26F-4A2F-9013-B9A409370BF5")
                .replace("\"type\"", "\"acquiredAt\": \"2024-02-29\", \"type\"");
        mvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.acquisition.acquiredAt").value("2024-02-29"));
        mvc.perform(put("/games/e89ea45b-904f-44ed-8d1d-5a5d691d348a")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
    }

    private static Stream<String> invalidRequests() {
        return Stream.of(
                "{",
                DIGITAL.replace("DIGITAL", "INVALID"),
                DIGITAL.replace("\"Hades\"", "123"),
                DIGITAL.replace("\"Hades\"", "true"),
                DIGITAL.replace("\"Hades\"", "1.5"),
                DIGITAL.replace("\"title\"", "\"hasBox\": \"false\", \"title\""),
                DIGITAL.replace("\"title\"", "\"hasManual\": 0, \"title\""),
                DIGITAL.replace("\"type\"", "\"acquiredAt\": [2020, 1, 1], \"type\""),
                DIGITAL.replace("\"type\"", "\"acquiredAt\": \"2025-02-29\", \"type\""),
                DIGITAL.replace("\"type\": \"GIFTED\"", """
                        "type": "PURCHASED", "price": {"amount": "12.30", "currency": "EUR"}
                        """),
                DIGITAL.replace("714ef6d3-d26f-4a2f-9013-b9a409370bf5", "cU7209JvSi+QE7mkCTcL9Q=="),
                DIGITAL.replace("714ef6d3-d26f-4a2f-9013-b9a409370bf5", "1-1-1-1-1"),
                DIGITAL.replace("\"title\"", "\"purchasePrice\": 99, \"title\""),
                DIGITAL.replace("\"title\"", "\"hasBox\": null, \"title\""),
                DIGITAL.replace("\"title\"", "\"hasManual\": null, \"title\""),
                DIGITAL.replace("\"type\"", "\"unknown\": 1, \"type\"")
        );
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void shouldRejectUnreadableOrUnsupportedInput(String body) throws Exception {
        mvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").exists())
                .andExpect(jsonPath("$.title").exists())
                .andExpect(jsonPath("$.detail").exists())
                .andExpect(jsonPath("$.instance").value("/games"))
                .andExpect(jsonPath("$.errors.body").exists());
    }

    @Test
    void shouldReturnProblemDetailsForNonNumericPageSize() throws Exception {
        mvc.perform(get("/games?size=two"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.size").exists());
    }

    @Test
    void shouldValidateUuidShapeBeforeLookingUpGames() throws Exception {
        mvc.perform(get("/games/1-1-1-1-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
        mvc.perform(get("/games?platformId=1-1-1-1-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.platformId").exists());
        mvc.perform(get("/games?platformId=a32c65c0-6459-4a87-9640-2ea9bbbc26ac"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldAcceptUppercaseGameId() throws Exception {
        mvc.perform(get("/games/E89EA45B-904F-44ED-8D1D-5A5D691D348A"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldReturnZeroBasedEmptyPage() throws Exception {
        mvc.perform(get("/games"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void shouldPreserveRequestedPageForConflictingFilters() throws Exception {
        mvc.perform(get("/games?format=DIGITAL&hasBox=false&page=2&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.first").value(false));
    }

    @Test
    void shouldIncludeAcquisitionInGameDetails() throws Exception {
        mvc.perform(get("/games/e89ea45b-904f-44ed-8d1d-5a5d691d348a"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.platform.name").value("PlayStation 3"))
                .andExpect(jsonPath("$.acquisition.type").value("PURCHASED"))
                .andExpect(jsonPath("$.acquisition.acquiredAt").value("2026-07-18"))
                .andExpect(jsonPath("$.acquisition.price.amount").value(8.50))
                .andExpect(jsonPath("$.acquisition.price.currency").value("EUR"))
                .andExpect(jsonPath("$.purchasePrice").doesNotExist());
    }

    @Test
    void shouldDescribeMissingCopy() throws Exception {
        String path = "/games/00000000-0000-0000-0000-000000000000";
        mvc.perform(get(path))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.instance").value(path))
                .andExpect(jsonPath("$.type").exists())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void shouldCreateDigitalGift() throws Exception {
        MvcResult result = mvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON).content(DIGITAL))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.hasBox").value(false))
                .andExpect(jsonPath("$.hasManual").value(false))
                .andExpect(jsonPath("$.acquisition.type").value("GIFTED"))
                .andExpect(jsonPath("$.platform.name").value("Nintendo Switch"))
                .andReturn();
        String id = com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        assertThat(result.getResponse().getHeader("Location")).isEqualTo("/games/" + id);
    }

    @Test
    void shouldReportMissingPhysicalFieldsAndPrice() throws Exception {
        String body = DIGITAL.replace("DIGITAL", "PHYSICAL").replace("GIFTED", "PURCHASED");
        mvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.condition").exists())
                .andExpect(jsonPath("$.errors.hasBox").exists())
                .andExpect(jsonPath("$.errors.hasManual").exists())
                .andExpect(jsonPath("$.errors['acquisition.price']").exists());
    }

    @Test
    void shouldApplyPhysicalAndPurchaseRulesToPut() throws Exception {
        String body = DIGITAL.replace("DIGITAL", "PHYSICAL").replace("GIFTED", "PURCHASED");
        mvc.perform(put("/games/e89ea45b-904f-44ed-8d1d-5a5d691d348a")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.condition").exists())
                .andExpect(jsonPath("$.errors['acquisition.price']").exists());
    }

    @Test
    void shouldRejectBlankTitle() throws Exception {
        mvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON).content(DIGITAL.replace("Hades", " ")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.title").exists());
    }

    @Test
    void shouldAcceptPhysicalPurchaseWithExplicitFalseFlags() throws Exception {
        String body = """
                {
                  "title": "Hades",
                  "platformId": "714ef6d3-d26f-4a2f-9013-b9a409370bf5",
                  "format": "PHYSICAL", "region": "PAL", "status": "PLAYING",
                  "condition": "GOOD", "hasBox": false, "hasManual": false,
                  "coverUrl": "https://example.com/cover.jpg",
                  "acquisition": {"type": "PURCHASED", "price": {"amount": 12.49, "currency": "EUR"}}
                }
                """;
        mvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.hasBox").value(false))
                .andExpect(jsonPath("$.acquisition.price.amount").value(12.49));
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void shouldRejectInvalidReplacement(String body) throws Exception {
        mvc.perform(put("/games/e89ea45b-904f-44ed-8d1d-5a5d691d348a")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.body").exists());
    }

    @Test
    void shouldReplacePhysicalCopyWithDigitalGift() throws Exception {
        String id = "e89ea45b-904f-44ed-8d1d-5a5d691d348a";
        mvc.perform(put("/games/{id}", id).contentType(MediaType.APPLICATION_JSON).content(DIGITAL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.createdAt").value("2026-08-22T10:15:30Z"))
                .andExpect(jsonPath("$.format").value("DIGITAL"))
                .andExpect(jsonPath("$.condition").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.acquisition.type").value("GIFTED"));
    }

    @Test
    void shouldDistinguishMissingGameAndPlatform() throws Exception {
        String missing = "00000000-0000-0000-0000-000000000000";
        mvc.perform(put("/games/{id}", missing).contentType(MediaType.APPLICATION_JSON).content(DIGITAL))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No game exists with the supplied identifier."));
        String body = DIGITAL.replace("714ef6d3-d26f-4a2f-9013-b9a409370bf5", missing);
        mvc.perform(put("/games/e89ea45b-904f-44ed-8d1d-5a5d691d348a")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No platform exists with the supplied identifier."));
    }

    @Test
    void shouldDeleteCopyWithoutResponseBody() throws Exception {
        mvc.perform(delete("/games/e89ea45b-904f-44ed-8d1d-5a5d691d348a"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @ParameterizedTest
    @ValueSource(strings = {"invalid", "1-1-1-1-1"})
    void shouldRejectMalformedDeleteId(String id) throws Exception {
        mvc.perform(delete("/games/{id}", id))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.id").exists());
    }

    @Test
    void shouldReportMissingDeleteTarget() throws Exception {
        mvc.perform(delete("/games/00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }
}
