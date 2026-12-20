package dev.tikhonov.eventmanager.location;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Реализация {@link LocationRepository} поверх JPA.
 * Переводит {@link Location} в {@link LocationEntity} и обратно через {@link LocationEntityConverter}.
 */
@Repository
public class LocationRepositoryImpl implements LocationRepository {

    private final LocationJpaRepository locationJpaRepository;

    private final LocationEntityConverter entityConverter;

    /**
     * Создаёт репозиторий с JPA-доступом и конвертером entity.
     *
     * @param locationJpaRepository репозиторий Spring Data для {@link LocationEntity}
     * @param entityConverter       конвертер между entity и доменной моделью
     */
    public LocationRepositoryImpl(
            LocationJpaRepository locationJpaRepository,
            LocationEntityConverter entityConverter
    ) {
        this.locationJpaRepository = locationJpaRepository;
        this.entityConverter = entityConverter;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Location> findAll() {
        return locationJpaRepository.findAll()
                .stream()
                .map(entityConverter::toDomain)
                .toList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Location> findById(Long locationId) {
        return locationJpaRepository.findById(locationId)
                .map(entityConverter::toDomain);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Location save(Location location) {
        var savedEntity = locationJpaRepository.save(
                entityConverter.toEntity(location)
        );

        return entityConverter.toDomain(savedEntity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Location> update(Location location) {
        return locationJpaRepository.findById(location.id())
                .map(existingEntity -> {
                    entityConverter.copyToEntity(location, existingEntity);
                    var savedEntity = locationJpaRepository.save(existingEntity);
                    return entityConverter.toDomain(savedEntity);
                });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean delete(Location location) {
        return locationJpaRepository.deleteLocationById(location.id()) > 0;
    }
}
