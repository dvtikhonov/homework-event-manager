package dev.tikhonov.eventmanager.web;

import dev.tikhonov.eventmanager.exception.ResourceNotFoundException;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.stream.Collectors;

/**
 * Глобальный обработчик исключений REST API.
 * Преобразует ошибки в {@link ErrorMessageResponse} и подходящий HTTP-статус.
 * Наследует {@link ResponseEntityExceptionHandler}, чтобы штатные ошибки Spring MVC
 * сохраняли свои статусы: {@code 404}, {@code 405}, {@code 415} и другие.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Сообщение для ответа со статусом {@code 400 Bad Request}. */
    private static final String BAD_REQUEST_MESSAGE = "Некорректный запрос";

    /** Сообщение для ответа со статусом {@code 404 Not Found}. */
    private static final String NOT_FOUND_MESSAGE = "Сущность не найдена";

    /** Сообщение для ответа со статусом {@code 404 Not Found} при отсутствии маршрута. */
    private static final String RESOURCE_NOT_FOUND_MESSAGE = "Ресурс не найден";

    /** Сообщение для ответа со статусом {@code 405 Method Not Allowed}. */
    private static final String METHOD_NOT_ALLOWED_MESSAGE = "Метод не поддерживается";

    /** Сообщение для ответа со статусом {@code 415 Unsupported Media Type}. */
    private static final String UNSUPPORTED_MEDIA_TYPE_MESSAGE = "Неподдерживаемый тип содержимого";

    /** Сообщение для ответа со статусом {@code 500 Internal Server Error}. */
    private static final String INTERNAL_ERROR_MESSAGE = "Внутренняя ошибка сервера";

    /**
     * Детальное сообщение при нарушении ограничений БД.
     * Не содержит SQL и внутренних деталей драйвера.
     */
    private static final String DATA_INTEGRITY_VIOLATION_MESSAGE =
            "Данные не соответствуют ограничениям базы данных";

    /**
     * Обрабатывает неверный тип параметра пути.
     *
     * @param exception исключение несоответствия типа аргумента
     * @return описание ошибки и статус {@code 400 Bad Request}
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorMessageResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException exception
    ) {
        log.warn("Got bad request exception", exception);

        return badRequest(exception.getMessage());
    }

    /**
     * Обрабатывает нарушение ограничений целостности БД.
     * SQL из сообщения исключения в ответ не попадает.
     *
     * @param exception исключение нарушения ограничений данных
     * @return описание ошибки и статус {@code 400 Bad Request}
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorMessageResponse> handleDataIntegrityViolation(
            DataIntegrityViolationException exception
    ) {
        log.warn("Got data integrity violation", exception);

        return badRequest(DATA_INTEGRITY_VIOLATION_MESSAGE);
    }

    /**
     * Обрабатывает отсутствие ресурса.
     *
     * @param exception прикладное исключение «ресурс не найден»
     * @return описание ошибки и статус {@code 404 Not Found}
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorMessageResponse> handleNotFoundException(
            ResourceNotFoundException exception
    ) {
        log.warn("Got not found exception", exception);

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(errorResponse(NOT_FOUND_MESSAGE, exception.getMessage()));
    }

    /**
     * Обрабатывает любое необработанное исключение, которое не является
     * штатной ошибкой Spring MVC.
     * Внутренние детали пишутся в лог и в ответ клиенту не попадают:
     * {@code detailedMessage} остаётся пустым.
     *
     * @param exception необработанное исключение
     * @return описание ошибки и статус {@code 500 Internal Server Error}
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorMessageResponse> handleUnexpectedException(Exception exception) {
        log.error("Got unexpected exception", exception);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse(INTERNAL_ERROR_MESSAGE, ""));
    }

    /**
     * Сохраняет прежний формат детального сообщения валидации {@code @Valid}.
     *
     * @param exception исключение валидации тела запроса
     * @param headers   заголовки ответа
     * @param status    HTTP-статус
     * @param request   текущий запрос
     * @return ответ с телом {@link ErrorMessageResponse}
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        return handleExceptionInternal(
                exception,
                constructMethodArgumentNotValidMessage(exception),
                headers,
                status,
                request
        );
    }

    /**
     * Подменяет стандартное тело Spring MVC на контракт {@link ErrorMessageResponse}.
     *
     * @param exception  обработанное исключение
     * @param body       тело, подготовленное базовым обработчиком
     * @param headers    заголовки ответа, включая {@code Allow} для {@code 405}
     * @param statusCode HTTP-статус
     * @param request    текущий запрос
     * @return ответ с телом {@link ErrorMessageResponse} либо {@code null}, если ответ уже записан
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception,
            @Nullable Object body,
            HttpHeaders headers,
            HttpStatusCode statusCode,
            WebRequest request
    ) {
        ResponseEntity<Object> frameworkResponse = super.handleExceptionInternal(
                exception,
                body,
                headers,
                statusCode,
                request
        );
        if (frameworkResponse == null) {
            return null;
        }

        if (statusCode.is5xxServerError()) {
            log.error("Got server exception", exception);
        } else if (exception instanceof MethodArgumentNotValidException) {
            log.warn("Got validation exception", exception);
        } else {
            log.warn("Got request exception", exception);
        }

        String responseDetailedMessage = statusCode.is5xxServerError()
                ? ""
                : detailedMessage(exception, body);

        return new ResponseEntity<>(
                errorResponse(messageForStatus(statusCode), responseDetailedMessage),
                frameworkResponse.getHeaders(),
                frameworkResponse.getStatusCode()
        );
    }

    /**
     * Собирает ответ со статусом {@code 400 Bad Request}.
     *
     * @param detailedMessage детальное описание ошибки
     * @return ответ с телом {@link ErrorMessageResponse}
     */
    private static ResponseEntity<ErrorMessageResponse> badRequest(String detailedMessage) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorResponse(BAD_REQUEST_MESSAGE, detailedMessage));
    }

    /**
     * Создаёт тело ответа об ошибке с текущим временем, обрезанным до секунд.
     *
     * @param message         краткое сообщение об ошибке
     * @param detailedMessage детальное описание ошибки
     * @return заполненный {@link ErrorMessageResponse}
     */
    private static ErrorMessageResponse errorResponse(String message, String detailedMessage) {
        return new ErrorMessageResponse(
                message,
                detailedMessage,
                LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)
        );
    }

    /**
     * Подбирает краткое сообщение по HTTP-статусу штатной ошибки MVC.
     *
     * @param statusCode статус ответа
     * @return человеко-читаемое сообщение
     */
    private static String messageForStatus(HttpStatusCode statusCode) {
        return switch (statusCode.value()) {
            case 400 -> BAD_REQUEST_MESSAGE;
            case 404 -> RESOURCE_NOT_FOUND_MESSAGE;
            case 405 -> METHOD_NOT_ALLOWED_MESSAGE;
            case 415 -> UNSUPPORTED_MEDIA_TYPE_MESSAGE;
            default -> statusCode.is5xxServerError()
                    ? INTERNAL_ERROR_MESSAGE
                    : BAD_REQUEST_MESSAGE;
        };
    }

    /**
     * Выбирает детальное описание ошибки для тела ответа.
     *
     * @param exception обработанное исключение
     * @param body      тело, подготовленное базовым обработчиком
     * @return детальное сообщение
     */
    private static String detailedMessage(Exception exception, @Nullable Object body) {
        if (body instanceof String detailed && !detailed.isBlank()) {
            return detailed;
        }

        String exceptionMessage = exception.getMessage();
        if (exceptionMessage != null && !exceptionMessage.isBlank()) {
            return exceptionMessage;
        }

        return exception.getClass().getSimpleName();
    }

    /**
     * Собирает детальное сообщение из ошибок валидации полей.
     * Каждая ошибка записывается в виде {@code поле: сообщение}, элементы разделяются запятой.
     *
     * @param exception исключение валидации {@code @Valid}
     * @return строка с перечислением ошибок полей
     */
    private static String constructMethodArgumentNotValidMessage(
            MethodArgumentNotValidException exception
    ) {
        return exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));
    }
}
