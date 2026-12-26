package dev.tikhonov.eventmanager;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

import java.security.SecureRandom;

/**
 * Базовый класс интеграционных тестов.
 * Поднимает полный Spring-контекст, MockMvc и отдельную PostgreSQL в Testcontainers.
 * Параметры подключения читаются из {@code application-test.properties}.
 */
@AutoConfigureMockMvc
@SpringBootTest
@ActiveProfiles("test")
public class AbstractTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    protected final SecureRandom secureRandom = new SecureRandom();

    /**
     * Общий контейнер PostgreSQL для всех интеграционных тестов.
     * Стартует один раз до загрузки контекста и живёт до завершения JVM.
     */
    public static final PostgreSQLContainer POSTGRES_CONTAINER =
            new PostgreSQLContainer("postgres:16")
                    .withDatabaseName("postgres_test")
                    .withUsername("postgres")
                    .withPassword("root");

    static {
        POSTGRES_CONTAINER.start();
    }

    /**
     * Передаёт случайный порт контейнера в {@code application-test.properties}.
     *
     * @param registry реестр динамических свойств Spring Test
     */
    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("test.postgres.port", POSTGRES_CONTAINER::getFirstMappedPort);
    }

    /**
     * Возвращает случайное целое число для уникальных тестовых данных.
     *
     * @return неотрицательное случайное значение
     */
    public int getRandomInt() {
        return secureRandom.nextInt(Integer.MAX_VALUE);
    }
}
