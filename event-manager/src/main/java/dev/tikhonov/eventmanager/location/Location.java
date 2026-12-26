package dev.tikhonov.eventmanager.location;

/**
 * Доменная модель локации.
 * Отделяет бизнес-слой от HTTP DTO и JPA-сущности.
 *
 * @param id          идентификатор локации; {@code null} до сохранения новой записи
 * @param name        название локации
 * @param address     адрес локации
 * @param capacity    вместимость локации
 * @param description описание локации, может быть {@code null}
 */
public record Location(
        Long id,
        String name,
        String address,
        Integer capacity,
        String description
) {
}
