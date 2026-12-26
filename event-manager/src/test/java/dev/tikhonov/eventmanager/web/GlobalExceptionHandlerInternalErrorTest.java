package dev.tikhonov.eventmanager.web;

import dev.tikhonov.eventmanager.AbstractTest;
import dev.tikhonov.eventmanager.location.LocationService;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Проверяет fallback глобального обработчика: необработанное исключение
 * должно вернуться клиенту как {@code 500} и {@link ErrorMessageResponse}.
 * Внутренние детали исключения в ответ не попадают: {@code detailedMessage} пустой.
 */
class GlobalExceptionHandlerInternalErrorTest extends AbstractTest {

    private static final String DATE_TIME_PATTERN = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}";

    @MockitoBean
    private LocationService locationService;

    /**
     * Сбой сервисного слоя проходит через {@link GlobalExceptionHandler}
     * и отдаёт контракт внутренней ошибки OpenAPI без деталей исключения.
     */
    @Test
    void unexpectedExceptionReturnsInternalServerErrorContract() throws Exception {
        when(locationService.getAllLocations())
                .thenThrow(new IllegalStateException("storage is unavailable"));

        mockMvc.perform(get("/locations"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Внутренняя ошибка сервера"))
                .andExpect(jsonPath("$.detailedMessage").value(""))
                .andExpect(content().string(not(containsString("storage is unavailable"))))
                .andExpect(jsonPath("$.dateTime").value(matchesPattern(DATE_TIME_PATTERN)));
    }
}
