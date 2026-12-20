package dev.tikhonov.eventmanager.location;

import dev.tikhonov.eventmanager.web.ErrorMessageResponse;
import dev.tikhonov.eventmanager.web.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Проверяет, что нарушение ограничений таблицы {@code locations}
 * перехватывается и отдаётся клиенту без SQL в тексте ошибки.
 */
@SpringBootTest
class LocationConstraintViolationIT {

    @Autowired
    private LocationJpaRepository locationJpaRepository;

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
