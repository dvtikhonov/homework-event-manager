package dev.tikhonov.eventmanager.web;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

/**
 * Единое тело ответа об ошибке API.
 *
 * @param message         человеко-читаемое сообщение об ошибке
 * @param detailedMessage более детальное сообщение об ошибке
 * @param dateTime        дата и время возникновения ошибки
 */
public record ErrorMessageResponse(
        String message,
        String detailedMessage,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime dateTime
) {
}
