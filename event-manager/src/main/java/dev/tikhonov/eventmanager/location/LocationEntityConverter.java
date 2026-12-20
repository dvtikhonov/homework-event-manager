package dev.tikhonov.eventmanager.location;

import org.springframework.stereotype.Component;

/**
 * Конвертер между доменной моделью {@link Location} и JPA-сущностью {@link LocationEntity}.
 */
@Component
public class LocationEntityConverter {

    /**
     * Преобразует доменную модель в persistence-сущность.
     *
     * @param location доменная модель локации
     * @return JPA-сущность с теми же полями
     */
    public LocationEntity toEntity(Location location) {
        return new LocationEntity(
                location.id(),
                location.name(),
                location.address(),
                location.capacity(),
                location.description()
        );
    }

    /**
     * Преобразует persistence-сущность в доменную модель.
     *
     * @param locationEntity JPA-сущность локации
     * @return доменная модель с теми же полями
     */
    public Location toDomain(LocationEntity locationEntity) {
        return new Location(
                locationEntity.getId(),
                locationEntity.getName(),
                locationEntity.getAddress(),
                locationEntity.getCapacity(),
                locationEntity.getDescription()
        );
    }

    /**
     * Записывает поля доменной модели в уже загруженную persistence-сущность.
     * Идентификатор не меняется: обновляется та же managed-запись.
     *
     * @param location       доменная модель с новыми значениями полей
     * @param locationEntity найденная JPA-сущность, которую нужно обновить
     */
    public void copyToEntity(Location location, LocationEntity locationEntity) {
        locationEntity.setName(location.name());
        locationEntity.setAddress(location.address());
        locationEntity.setCapacity(location.capacity());
        locationEntity.setDescription(location.description());
    }
}
