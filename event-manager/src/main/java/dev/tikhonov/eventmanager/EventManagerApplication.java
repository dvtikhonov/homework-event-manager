package dev.tikhonov.eventmanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Точка входа сервиса {@code event-manager}.
 * Запускает Spring Boot-приложение и поднимает REST API, JPA и миграции Liquibase.
 */
@SpringBootApplication
public class EventManagerApplication {

    /**
     * Запускает приложение Spring Boot.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        SpringApplication.run(EventManagerApplication.class, args);
    }

}
