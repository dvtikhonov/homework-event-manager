package dev.tikhonov.eventmanager.web;

import dev.tikhonov.eventmanager.AbstractTest;
import dev.tikhonov.eventmanager.location.LocationDto;
import dev.tikhonov.eventmanager.location.LocationJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Интеграционные проверки контура {@link GlobalExceptionHandler}.
 * Все ошибки REST API должны возвращаться в формате {@link ErrorMessageResponse}
 * из OpenAPI: {@code message}, {@code detailedMessage}, {@code dateTime}.
 */
class GlobalExceptionHandlerTest extends AbstractTest {

    private static final String DATE_TIME_PATTERN = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}";

    private static final String VALID_BODY = """
            {"name":"Hall","address":"Street 1","capacity":10,"description":"Main hall"}
            """;

    private static final String MISSING_LOCATION_ID = "999999";

    @Autowired
    private LocationJpaRepository locationJpaRepository;

    /**
     * Очищает таблицу локаций перед каждым негативным сценарием.
     */
    @BeforeEach
    void cleanLocations() {
        locationJpaRepository.deleteAll();
    }

    /**
     * Невалидное тело POST даёт {@code 400} и контракт ошибки OpenAPI.
     */
    @Test
    void createWithInvalidBodyReturnsBadRequestErrorContract() throws Exception {
        String invalidBody = """
                {"name":"","address":"","capacity":1}
                """;

        assertErrorContract(
                mockMvc.perform(post("/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody)),
                400,
                "Некорректный запрос"
        ).andExpect(jsonPath("$.detailedMessage", containsString("name")))
                .andExpect(jsonPath("$.detailedMessage", containsString("address")))
                .andExpect(jsonPath("$.detailedMessage", containsString("capacity")));
    }

    /**
     * Невалидное тело PUT даёт {@code 400} в том же формате ошибки.
     */
    @Test
    void updateWithInvalidBodyReturnsBadRequestErrorContract() throws Exception {
        long locationId = createLocation();
        String invalidBody = """
                {"name":"Hall","address":"Street 1","capacity":4}
                """;

        assertErrorContract(
                mockMvc.perform(put("/locations/{locationId}", locationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody)),
                400,
                "Некорректный запрос"
        ).andExpect(jsonPath("$.detailedMessage", containsString("capacity")));
    }

    /**
     * Повреждённый JSON даёт {@code 400} через глобальный обработчик.
     */
    @Test
    void malformedJsonReturnsBadRequestErrorContract() throws Exception {
        assertErrorContract(
                mockMvc.perform(post("/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json")),
                400,
                "Некорректный запрос"
        );
    }

    /**
     * Нечисловой {@code locationId} даёт {@code 400} и формат {@link ErrorMessageResponse}.
     */
    @Test
    void nonNumericLocationIdReturnsBadRequestErrorContract() throws Exception {
        assertErrorContract(
                mockMvc.perform(get("/locations/{locationId}", "abc")),
                400,
                "Некорректный запрос"
        );
    }

    /**
     * GET отсутствующей локации даёт {@code 404} и сообщение из OpenAPI.
     */
    @Test
    void getMissingLocationReturnsNotFoundErrorContract() throws Exception {
        assertErrorContract(
                mockMvc.perform(get("/locations/{locationId}", MISSING_LOCATION_ID)),
                404,
                "Сущность не найдена"
        ).andExpect(jsonPath("$.detailedMessage")
                .value("Не найдена локация по id=" + MISSING_LOCATION_ID));
    }

    /**
     * PUT отсутствующей локации даёт {@code 404} и формат ошибки API.
     */
    @Test
    void updateMissingLocationReturnsNotFoundErrorContract() throws Exception {
        assertErrorContract(
                mockMvc.perform(put("/locations/{locationId}", MISSING_LOCATION_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY)),
                404,
                "Сущность не найдена"
        ).andExpect(jsonPath("$.detailedMessage")
                .value("Не найдена локация по id=" + MISSING_LOCATION_ID));
    }

    /**
     * DELETE отсутствующей локации даёт {@code 404} и формат ошибки API.
     */
    @Test
    void deleteMissingLocationReturnsNotFoundErrorContract() throws Exception {
        assertErrorContract(
                mockMvc.perform(delete("/locations/{locationId}", MISSING_LOCATION_ID)),
                404,
                "Сущность не найдена"
        ).andExpect(jsonPath("$.detailedMessage")
                .value("Не найдена локация по id=" + MISSING_LOCATION_ID));
    }

    /**
     * Неизвестный маршрут тоже проходит через глобальный обработчик
     * и возвращает {@link ErrorMessageResponse}.
     */
    @Test
    void unknownRouteReturnsNotFoundErrorContract() throws Exception {
        assertErrorContract(
                mockMvc.perform(get("/unknown-resource")),
                404,
                "Ресурс не найден"
        );
    }

    /**
     * Неподдерживаемый HTTP-метод сохраняет статус {@code 405}
     * и подменяет тело на контракт ошибки API.
     */
    @Test
    void unsupportedMethodReturnsMethodNotAllowedErrorContract() throws Exception {
        assertErrorContract(
                mockMvc.perform(patch("/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY)),
                405,
                "Метод не поддерживается"
        ).andExpect(header().exists("Allow"));
    }

    /**
     * Неподдерживаемый {@code Content-Type} даёт {@code 415}
     * и формат {@link ErrorMessageResponse}.
     */
    @Test
    void unsupportedMediaTypeReturnsErrorContract() throws Exception {
        assertErrorContract(
                mockMvc.perform(post("/locations")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("name=Hall")),
                415,
                "Неподдерживаемый тип содержимого"
        );
    }

    /**
     * Проверяет обязательные поля {@link ErrorMessageResponse} и HTTP-статус.
     *
     * @param actions         выполняемый запрос MockMvc
     * @param expectedStatus  ожидаемый HTTP-статус
     * @param expectedMessage ожидаемое краткое сообщение из контракта
     * @return тот же {@link ResultActions} для дополнительных проверок
     */
    private ResultActions assertErrorContract(
            ResultActions actions,
            int expectedStatus,
            String expectedMessage
    ) throws Exception {
        return actions
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.message").value(expectedMessage))
                .andExpect(jsonPath("$.detailedMessage").isNotEmpty())
                .andExpect(jsonPath("$.dateTime").value(matchesPattern(DATE_TIME_PATTERN)));
    }

    /**
     * Создаёт валидную локацию и возвращает её идентификатор.
     *
     * @return id созданной локации
     */
    private long createLocation() throws Exception {
        MvcResult result = mockMvc.perform(post("/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andReturn();

        LocationDto created = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                LocationDto.class
        );
        return created.id();
    }
}
