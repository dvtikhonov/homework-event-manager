package dev.tikhonov.eventmanager;

import dev.tikhonov.eventmanager.location.LocationJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Проверяет, что Spring-контекст приложения поднимается без ошибок
 * на отдельной тестовой базе и применяет миграции Liquibase.
 */
class EventManagerApplicationTests extends AbstractTest {

    @Autowired
    private LocationJpaRepository locationJpaRepository;

    /**
     * Загружает контекст Spring Boot и проверяет доступность таблицы локаций.
     */
    @Test
    void contextLoads() {
        assertTrue(POSTGRES_CONTAINER.isRunning());
        locationJpaRepository.count();
    }
}
