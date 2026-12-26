package dev.tikhonov.eventmanager.exception;

/**
 * Прикладное исключение: запрошенный ресурс отсутствует.
 * Сервисный слой сообщает об этом типом приложения.
 * Веб-слой отображает его в HTTP {@code 404}.
 */
public class ResourceNotFoundException extends RuntimeException {

    /**
     * Создаёт исключение с описанием отсутствующего ресурса.
     *
     * @param message текст ошибки для логов и детального ответа API
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
