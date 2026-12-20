package com.gamevault.application;

import com.gamevault.api.GamesProblemHandler;
import com.gamevault.api.SpringGamesApiDelegate;
import com.gamevault.api.openapi.GamesApiController;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new GamesApiController(new SpringGamesApiDelegate()))
            .setControllerAdvice(new GamesProblemHandler())
            .build();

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
                .andExpect(jsonPath("$.errors.condition").exists())
                .andExpect(jsonPath("$.errors.hasBox").exists())
                .andExpect(jsonPath("$.errors.hasManual").exists())
                .andExpect(jsonPath("$.errors['acquisition.price']").exists());
    }

    @Test
    void shouldRejectBlankTitle() throws Exception {
        mvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON).content(DIGITAL.replace("Hades", " ")))
                .andExpect(status().isBadRequest())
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

    @Test
    void shouldRejectMalformedDeleteId() throws Exception {
        mvc.perform(delete("/games/invalid"))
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
