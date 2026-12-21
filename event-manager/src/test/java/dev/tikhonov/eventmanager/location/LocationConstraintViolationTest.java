package dev.tikhonov.eventmanager.location;

import dev.tikhonov.eventmanager.AbstractTest;
import dev.tikhonov.eventmanager.web.ErrorMessageResponse;
import dev.tikhonov.eventmanager.web.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Проверяет ограничения таблицы {@code locations} на тестовой базе
 * и ответ REST API в формате {@link ErrorMessageResponse}.
 */
class LocationConstraintViolationTest extends AbstractTest {

    private static final String DATE_TIME_PATTERN = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}";

    @Autowired
    private LocationJpaRepository locationJpaRepository;

    /**
     * Слишком длинное имя, прошедшее бы до БД, отклоняется валидацией API
     * и возвращает контракт ошибки {@code 400}.
     */
    @Test
    void tooLongNameIsRejectedByApiWithErrorContract() throws Exception {
        String body = """
                {"name":"%s","address":"Street 1","capacity":10}
                """.formatted("n".repeat(256));

        mockMvc.perform(post("/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Некорректный запрос"))
                .andExpect(jsonPath("$.detailedMessage", containsString("name")))
                .andExpect(jsonPath("$.dateTime").value(matchesPattern(DATE_TIME_PATTERN)));
    }

    /**
     * Сохранение слишком длинного имени должно падать на ограничении БД,
     * а обработчик должен вернуть {@code 400} без SQL в {@code detailedMessage}.
     */
    @Test
    void tooLongNameIsMappedToBadRequestWithoutSql() {
        LocationEntity entity = new LocationEntity(
                null,
                "n".repeat(256),
                "address",
                10,
                null
        );

        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> locationJpaRepository.saveAndFlush(entity)
        );

        DataIntegrityViolationException integrityViolation = assertInstanceOf(
                DataIntegrityViolationException.class,
                thrown
        );

        ResponseEntity<ErrorMessageResponse> response =
                new GlobalExceptionHandler().handleDataIntegrityViolation(integrityViolation);

        assertEquals(400, response.getStatusCode().value());
        ErrorMessageResponse body = response.getBody();
        assertNotNull(body);
        assertEquals("Некорректный запрос", body.message());
        assertEquals("Данные не соответствуют ограничениям базы данных", body.detailedMessage());
        assertFalse(body.detailedMessage().toLowerCase().contains("sql"));
        assertFalse(body.detailedMessage().toLowerCase().contains("insert"));
        assertFalse(integrityViolation.getMessage().isBlank());
    }
}
