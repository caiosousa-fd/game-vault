package com.gamevault.application;

import com.gamevault.api.GamesProblemHandler;
import com.gamevault.api.SpringGamesApiDelegate;
import com.gamevault.api.openapi.GamesApiController;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GamesHttpTest {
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
}
