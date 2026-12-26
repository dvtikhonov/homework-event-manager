package dev.tikhonov.eventmanager.unit.location;

import dev.tikhonov.eventmanager.exception.ResourceNotFoundException;
import dev.tikhonov.eventmanager.location.Location;
import dev.tikhonov.eventmanager.location.LocationRepository;
import dev.tikhonov.eventmanager.location.LocationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit-тесты {@link LocationService} с моком {@link LocationRepository}.
 * Проверяют бизнес-правила CRUD без Spring-контекста и базы данных.
 * Каждая операция API должна вызвать репозиторий ровно один раз
 * и не должна выполнять лишние CRUD-вызовы.
 */
@ExtendWith(MockitoExtension.class)
class LocationServiceTest {

    private static final Long LOCATION_ID = 1L;

    private static final Location EXISTING_LOCATION = new Location(
            LOCATION_ID,
            "Hall",
            "Street 1",
            10,
            "Main hall"
    );

    @Mock
    private LocationRepository locationRepository;

    @InjectMocks
    private LocationService locationService;

    @Captor
    private ArgumentCaptor<Location> locationCaptor;

    /**
     * После каждого теста убеждается, что сервис не сделал незаявленных вызовов репозитория.
     */
    @AfterEach
    void verifyNoUnexpectedRepositoryCalls() {
        verifyNoMoreInteractions(locationRepository);
    }

    /**
     * Список локаций возвращается из репозитория без изменений.
     */
    @Test
    void getAllLocationsReturnsRepositoryResult() {
        when(locationRepository.findAll()).thenReturn(List.of(EXISTING_LOCATION));

        List<Location> locations = locationService.getAllLocations();

        assertEquals(List.of(EXISTING_LOCATION), locations);
        verify(locationRepository, times(1)).findAll();
    }

    /**
     * Поиск существующей локации возвращает доменную модель из репозитория.
     */
    @Test
    void getLocationByIdReturnsFoundLocation() {
        when(locationRepository.findById(LOCATION_ID)).thenReturn(Optional.of(EXISTING_LOCATION));

        Location location = locationService.getLocationById(LOCATION_ID);

        assertEquals(EXISTING_LOCATION, location);
        verify(locationRepository, times(1)).findById(LOCATION_ID);
    }

    /**
     * Поиск отсутствующей локации один раз читает репозиторий
     * и завершается {@link ResourceNotFoundException}.
     */
    @Test
    void getLocationByIdThrowsWhenMissing() {
        when(locationRepository.findById(LOCATION_ID)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> locationService.getLocationById(LOCATION_ID)
        );

        assertEquals("Не найдена локация по id=" + LOCATION_ID, exception.getMessage());
        verify(locationRepository, times(1)).findById(LOCATION_ID);
        verify(locationRepository, never()).save(any());
        verify(locationRepository, never()).update(any());
        verify(locationRepository, never()).delete(any());
    }

    /**
     * Создание один раз сохраняет локацию без заранее заданного идентификатора.
     */
    @Test
    void createLocationIgnoresIncomingIdAndSavesNewLocation() {
        Location locationToCreate = new Location(
                99L,
                "Hall",
                "Street 1",
                10,
                "Main hall"
        );
        when(locationRepository.save(any(Location.class))).thenReturn(EXISTING_LOCATION);

        Location createdLocation = locationService.createLocation(locationToCreate);

        verify(locationRepository, times(1)).save(locationCaptor.capture());
        Location savedLocation = locationCaptor.getValue();
        assertNull(savedLocation.id());
        assertEquals(locationToCreate.name(), savedLocation.name());
        assertEquals(locationToCreate.address(), savedLocation.address());
        assertEquals(locationToCreate.capacity(), savedLocation.capacity());
        assertEquals(locationToCreate.description(), savedLocation.description());
        assertEquals(EXISTING_LOCATION, createdLocation);
        verify(locationRepository, never()).findById(any());
        verify(locationRepository, never()).update(any());
        verify(locationRepository, never()).delete(any());
    }

    /**
     * Обновление один раз передаёт в репозиторий модель с id из пути и новыми полями.
     */
    @Test
    void updateLocationSavesFieldsWithPathId() {
        Location locationToUpdate = new Location(
                99L,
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
        when(locationRepository.update(any(Location.class))).thenReturn(Optional.of(updatedLocation));

        Location result = locationService.updateLocation(LOCATION_ID, locationToUpdate);

        verify(locationRepository, times(1)).update(locationCaptor.capture());
        Location locationSentToRepository = locationCaptor.getValue();
        assertEquals(LOCATION_ID, locationSentToRepository.id());
        assertEquals(locationToUpdate.name(), locationSentToRepository.name());
        assertEquals(locationToUpdate.address(), locationSentToRepository.address());
        assertEquals(locationToUpdate.capacity(), locationSentToRepository.capacity());
        assertEquals(locationToUpdate.description(), locationSentToRepository.description());
        assertEquals(updatedLocation, result);
        verify(locationRepository, never()).save(any());
        verify(locationRepository, never()).delete(any());
    }

    /**
     * Обновление отсутствующей локации один раз вызывает {@code update}
     * и завершается {@link ResourceNotFoundException}.
     */
    @Test
    void updateLocationThrowsWhenMissing() {
        when(locationRepository.update(any(Location.class))).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> locationService.updateLocation(LOCATION_ID, EXISTING_LOCATION)
        );

        assertEquals("Не найдена локация по id=" + LOCATION_ID, exception.getMessage());
        verify(locationRepository, times(1)).update(any(Location.class));
        verify(locationRepository, never()).save(any());
        verify(locationRepository, never()).delete(any());
    }

    /**
     * Удаление существующей локации один раз читает запись и один раз удаляет её.
     */
    @Test
    void deleteLocationDeletesFoundLocation() {
        when(locationRepository.findById(LOCATION_ID)).thenReturn(Optional.of(EXISTING_LOCATION));
        when(locationRepository.delete(EXISTING_LOCATION)).thenReturn(true);

        locationService.deleteLocation(LOCATION_ID);

        verify(locationRepository, times(1)).findById(LOCATION_ID);
        verify(locationRepository, times(1)).delete(EXISTING_LOCATION);
        verify(locationRepository, never()).save(any());
        verify(locationRepository, never()).update(any());
    }

    /**
     * Удаление отсутствующей локации один раз читает репозиторий
     * и не вызывает {@code delete}.
     */
    @Test
    void deleteLocationThrowsWhenMissingOnLoad() {
        when(locationRepository.findById(LOCATION_ID)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> locationService.deleteLocation(LOCATION_ID)
        );

        assertEquals("Не найдена локация по id=" + LOCATION_ID, exception.getMessage());
        verify(locationRepository, times(1)).findById(LOCATION_ID);
        verify(locationRepository, never()).delete(any());
        verify(locationRepository, never()).save(any());
        verify(locationRepository, never()).update(any());
    }

    /**
     * Если запись исчезла между загрузкой и удалением, сервис один раз читает
     * и один раз пытается удалить локацию, затем сообщает об её отсутствии.
     */
    @Test
    void deleteLocationThrowsWhenRowDisappearedBeforeDelete() {
        when(locationRepository.findById(LOCATION_ID)).thenReturn(Optional.of(EXISTING_LOCATION));
        when(locationRepository.delete(EXISTING_LOCATION)).thenReturn(false);

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> locationService.deleteLocation(LOCATION_ID)
        );

        assertEquals("Не найдена локация по id=" + LOCATION_ID, exception.getMessage());
        verify(locationRepository, times(1)).findById(LOCATION_ID);
        verify(locationRepository, times(1)).delete(EXISTING_LOCATION);
        verify(locationRepository, never()).save(any());
        verify(locationRepository, never()).update(any());
    }
}
