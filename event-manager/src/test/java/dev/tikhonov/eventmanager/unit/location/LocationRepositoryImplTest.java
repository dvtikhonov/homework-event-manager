package dev.tikhonov.eventmanager.unit.location;

import dev.tikhonov.eventmanager.location.Location;
import dev.tikhonov.eventmanager.location.LocationEntity;
import dev.tikhonov.eventmanager.location.LocationEntityConverter;
import dev.tikhonov.eventmanager.location.LocationJpaRepository;
import dev.tikhonov.eventmanager.location.LocationRepositoryImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit-тесты {@link LocationRepositoryImpl} с моками JPA-репозитория и конвертера.
 * Проверяют перевод между {@link Location} и {@link LocationEntity} без базы данных.
 * Каждая операция должна вызвать JPA и конвертер ровно нужное число раз
 * и не должна выполнять лишние обращения.
 */
@ExtendWith(MockitoExtension.class)
class LocationRepositoryImplTest {

    private static final Long LOCATION_ID = 1L;

    private static final Location LOCATION = new Location(
            LOCATION_ID,
            "Hall",
            "Street 1",
            10,
            "Main hall"
    );

    private static final LocationEntity LOCATION_ENTITY = new LocationEntity(
            LOCATION_ID,
            "Hall",
            "Street 1",
            10,
            "Main hall"
    );

    @Mock
    private LocationJpaRepository locationJpaRepository;

    @Mock
    private LocationEntityConverter entityConverter;

    @InjectMocks
    private LocationRepositoryImpl locationRepository;

    /**
     * После каждого теста убеждается, что не осталось незаявленных вызовов моков.
     */
    @AfterEach
    void verifyNoUnexpectedMockCalls() {
        verifyNoMoreInteractions(locationJpaRepository, entityConverter);
    }

    /**
     * Список entity из JPA один раз читается и переводится в доменные модели.
     */
    @Test
    void findAllMapsEntitiesToDomain() {
        when(locationJpaRepository.findAll()).thenReturn(List.of(LOCATION_ENTITY));
        when(entityConverter.toDomain(LOCATION_ENTITY)).thenReturn(LOCATION);

        List<Location> locations = locationRepository.findAll();

        assertEquals(List.of(LOCATION), locations);
        verify(locationJpaRepository, times(1)).findAll();
        verify(entityConverter, times(1)).toDomain(LOCATION_ENTITY);
        verify(locationJpaRepository, never()).save(any());
        verify(locationJpaRepository, never()).deleteLocationById(any());
    }

    /**
     * Найденная entity один раз читается и переводится в доменную модель.
     */
    @Test
    void findByIdMapsEntityToDomain() {
        when(locationJpaRepository.findById(LOCATION_ID)).thenReturn(Optional.of(LOCATION_ENTITY));
        when(entityConverter.toDomain(LOCATION_ENTITY)).thenReturn(LOCATION);

        Optional<Location> foundLocation = locationRepository.findById(LOCATION_ID);

        assertEquals(Optional.of(LOCATION), foundLocation);
        verify(locationJpaRepository, times(1)).findById(LOCATION_ID);
        verify(entityConverter, times(1)).toDomain(LOCATION_ENTITY);
        verify(locationJpaRepository, never()).save(any());
        verify(locationJpaRepository, never()).deleteLocationById(any());
    }

    /**
     * Отсутствие entity один раз читает JPA и не вызывает конвертер.
     */
    @Test
    void findByIdReturnsEmptyWhenEntityMissing() {
        when(locationJpaRepository.findById(LOCATION_ID)).thenReturn(Optional.empty());

        Optional<Location> foundLocation = locationRepository.findById(LOCATION_ID);

        assertTrue(foundLocation.isEmpty());
        verify(locationJpaRepository, times(1)).findById(LOCATION_ID);
        verify(entityConverter, never()).toDomain(any());
        verify(locationJpaRepository, never()).save(any());
        verify(locationJpaRepository, never()).deleteLocationById(any());
    }

    /**
     * Сохранение один раз переводит доменную модель в entity, пишет её и переводит обратно.
     */
    @Test
    void saveConvertsDomainToEntityAndBack() {
        Location locationToSave = new Location(null, "Hall", "Street 1", 10, "Main hall");
        LocationEntity entityToSave = new LocationEntity(null, "Hall", "Street 1", 10, "Main hall");
        when(entityConverter.toEntity(locationToSave)).thenReturn(entityToSave);
        when(locationJpaRepository.save(entityToSave)).thenReturn(LOCATION_ENTITY);
        when(entityConverter.toDomain(LOCATION_ENTITY)).thenReturn(LOCATION);

        Location savedLocation = locationRepository.save(locationToSave);

        assertEquals(LOCATION, savedLocation);
        verify(entityConverter, times(1)).toEntity(locationToSave);
        verify(locationJpaRepository, times(1)).save(entityToSave);
        verify(entityConverter, times(1)).toDomain(LOCATION_ENTITY);
        verify(locationJpaRepository, never()).deleteLocationById(any());
    }

    /**
     * Обновление один раз читает entity, копирует поля и сохраняет ту же запись.
     */
    @Test
    void updateCopiesFieldsToExistingEntity() {
        Location locationToUpdate = new Location(
                LOCATION_ID,
                "New hall",
                "Street 2",
                20,
                "Updated"
        );
        Location updatedLocation = new Location(
                LOCATION_ID,
                "New hall",
                "Street 2",
                20,
                "Updated"
        );
        when(locationJpaRepository.findById(LOCATION_ID)).thenReturn(Optional.of(LOCATION_ENTITY));
        when(locationJpaRepository.save(LOCATION_ENTITY)).thenReturn(LOCATION_ENTITY);
        when(entityConverter.toDomain(LOCATION_ENTITY)).thenReturn(updatedLocation);

        Optional<Location> result = locationRepository.update(locationToUpdate);

        assertEquals(Optional.of(updatedLocation), result);
        verify(locationJpaRepository, times(1)).findById(LOCATION_ID);
        verify(entityConverter, times(1)).copyToEntity(locationToUpdate, LOCATION_ENTITY);
        verify(locationJpaRepository, times(1)).save(LOCATION_ENTITY);
        verify(entityConverter, times(1)).toDomain(LOCATION_ENTITY);
        verify(locationJpaRepository, never()).deleteLocationById(any());
    }

    /**
     * Обновление отсутствующей entity один раз читает JPA и не вызывает сохранение.
     */
    @Test
    void updateReturnsEmptyWhenEntityMissing() {
        when(locationJpaRepository.findById(LOCATION_ID)).thenReturn(Optional.empty());

        Optional<Location> result = locationRepository.update(LOCATION);

        assertTrue(result.isEmpty());
        verify(locationJpaRepository, times(1)).findById(LOCATION_ID);
        verify(entityConverter, never()).copyToEntity(any(), any());
        verify(locationJpaRepository, never()).save(any());
        verify(entityConverter, never()).toDomain(any());
        verify(locationJpaRepository, never()).deleteLocationById(any());
    }

    /**
     * Удаление один раз вызывает JPA и возвращает {@code true}, если удалена одна строка.
     */
    @Test
    void deleteReturnsTrueWhenRowDeleted() {
        when(locationJpaRepository.deleteLocationById(LOCATION_ID)).thenReturn(1);

        boolean deleted = locationRepository.delete(LOCATION);

        assertTrue(deleted);
        verify(locationJpaRepository, times(1)).deleteLocationById(LOCATION_ID);
        verify(locationJpaRepository, never()).save(any());
        verify(locationJpaRepository, never()).findById(any());
    }

    /**
     * Удаление один раз вызывает JPA и возвращает {@code false}, если строки уже не было.
     */
    @Test
    void deleteReturnsFalseWhenRowMissing() {
        when(locationJpaRepository.deleteLocationById(LOCATION_ID)).thenReturn(0);

        boolean deleted = locationRepository.delete(LOCATION);

        assertFalse(deleted);
        verify(locationJpaRepository, times(1)).deleteLocationById(LOCATION_ID);
        verify(locationJpaRepository, never()).save(any());
        verify(locationJpaRepository, never()).findById(any());
    }
}
