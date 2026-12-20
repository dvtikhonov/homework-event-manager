package dev.tikhonov.eventmanager.location;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Проверяет, что отсутствие локации отдаётся как {@code 404}
 * через прикладное исключение, без зависимости от типа JPA.
 */
@SpringBootTest
@AutoConfigureMockMvc
class LocationNotFoundTest {

    private static final String MISSING_LOCATION_ID = "999999";

    private static final String UPDATE_BODY = """
            {"name":"Hall","address":"Street 1","capacity":10,"description":"x"}
            """;

    @Autowired
    private MockMvc mockMvc;

    /**
     * GET несуществующей локации должен вернуть {@code 404} и формат ошибки API.
     */
    @Test
    void getMissingLocationReturnsNotFound() throws Exception {
        mockMvc.perform(get("/locations/{locationId}", MISSING_LOCATION_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Сущность не найдена"))
                .andExpect(jsonPath("$.detailedMessage")
                        .value("Не найдена локация по id=" + MISSING_LOCATION_ID));
    }

    /**
     * PUT несуществующей локации должен вернуть {@code 404}.
     */
    @Test
    void updateMissingLocationReturnsNotFound() throws Exception {
        mockMvc.perform(put("/locations/{locationId}", MISSING_LOCATION_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Сущность не найдена"))
                .andExpect(jsonPath("$.detailedMessage")
                        .value("Не найдена локация по id=" + MISSING_LOCATION_ID));
    }

    /**
     * DELETE несуществующей локации должен вернуть {@code 404}.
     */
    @Test
    void deleteMissingLocationReturnsNotFound() throws Exception {
        mockMvc.perform(delete("/locations/{locationId}", MISSING_LOCATION_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Сущность не найдена"))
                .andExpect(jsonPath("$.detailedMessage")
                        .value("Не найдена локация по id=" + MISSING_LOCATION_ID));
    }
}
