package com.gamevault.application;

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
}
