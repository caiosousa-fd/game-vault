package com.gamevault.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class GamesHttpTest {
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
    void shouldIncludePurchaseInGameDetails() throws Exception {
        mvc.perform(get("/games/e89ea45b-904f-44ed-8d1d-5a5d691d348a"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.platform.name").value("PlayStation 3"))
                .andExpect(jsonPath("$.purchasePrice").value(8.50))
                .andExpect(jsonPath("$.currency").value("EUR"));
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
