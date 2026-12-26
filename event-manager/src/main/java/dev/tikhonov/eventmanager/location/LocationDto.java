package dev.tikhonov.eventmanager.location;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * DTO локации для HTTP API.
 * Используется и во входящих запросах, и в ответах контроллера.
 *
 * @param id          идентификатор локации; при создании может отсутствовать
 * @param name        название локации, обязательное непустое поле, не длиннее 255 символов
 * @param address     адрес локации, обязательное непустое поле, не длиннее 500 символов
 * @param capacity    вместимость локации, не меньше 5
 * @param description необязательное описание локации
 */
public record LocationDto(
        Long id,
        @NotBlank
        @Size(max = 255)
        String name,
        @NotBlank
        @Size(max = 500)
        String address,
        @NotNull
        @Min(5)
        Integer capacity,
        String description
) {
}
