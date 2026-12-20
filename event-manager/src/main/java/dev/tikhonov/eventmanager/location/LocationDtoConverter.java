package dev.tikhonov.eventmanager.location;

import org.springframework.stereotype.Component;

/**
 * Конвертер между API-моделью {@link LocationDto} и доменной моделью {@link Location}.
 */
@Component
public class LocationDtoConverter {

    /**
     * Преобразует DTO запроса в доменную модель.
     *
     * @param locationDto DTO локации из HTTP-запроса
     * @return доменная модель с теми же полями
     */
    public Location toDomain(LocationDto locationDto) {
        return new Location(
                locationDto.id(),
                locationDto.name(),
                locationDto.address(),
                locationDto.capacity(),
                locationDto.description()
        );
    }

    /**
     * Преобразует доменную модель в DTO ответа.
     *
     * @param location доменная модель локации
     * @return DTO для HTTP-ответа
     */
    public LocationDto toDto(Location location) {
        return new LocationDto(
                location.id(),
                location.name(),
                location.address(),
                location.capacity(),
                location.description()
        );
    }
}
