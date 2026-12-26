package dev.tikhonov.eventmanager.location;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST-контроллер CRUD-операций над локациями.
 * Принимает HTTP-запросы, валидирует DTO и делегирует бизнес-логику в {@link LocationService}.
 */
@RestController
@RequestMapping("/locations")
public class LocationController {

    private final LocationService locationService;

    private final LocationDtoConverter dtoConverter;

    /**
     * Создаёт контроллер с зависимостями сервисного слоя и конвертера DTO.
     *
     * @param locationService сервис локаций
     * @param dtoConverter    конвертер между DTO и доменной моделью
     */
    public LocationController(
            LocationService locationService,
            LocationDtoConverter dtoConverter
    ) {
        this.locationService = locationService;
        this.dtoConverter = dtoConverter;
    }

    /**
     * Возвращает список всех локаций.
     *
     * @return список DTO локаций
     */
    @GetMapping
    public List<LocationDto> getAllLocations() {
        return locationService.getAllLocations()
                .stream()
                .map(dtoConverter::toDto)
                .toList();
    }

    /**
     * Создаёт новую локацию.
     *
     * @param locationToCreate данные создаваемой локации
     * @return созданная локация и статус {@code 201 Created}
     */
    @PostMapping
    public ResponseEntity<LocationDto> createLocation(
            @RequestBody @Valid LocationDto locationToCreate
    ) {
        var createdLocation = locationService.createLocation(
                dtoConverter.toDomain(locationToCreate)
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(dtoConverter.toDto(createdLocation));
    }

    /**
     * Возвращает локацию по идентификатору.
     *
     * @param locationId идентификатор локации
     * @return DTO найденной локации
     */
    @GetMapping("/{locationId}")
    public LocationDto getLocationById(
            @PathVariable("locationId") Long locationId
    ) {
        return dtoConverter.toDto(
                locationService.getLocationById(locationId)
        );
    }

    /**
     * Обновляет существующую локацию.
     *
     * @param locationId       идентификатор локации
     * @param locationToUpdate новые данные локации
     * @return DTO обновлённой локации
     */
    @PutMapping("/{locationId}")
    public LocationDto updateLocation(
            @PathVariable("locationId") Long locationId,
            @RequestBody @Valid LocationDto locationToUpdate
    ) {
        var updatedLocation = locationService.updateLocation(
                locationId,
                dtoConverter.toDomain(locationToUpdate)
        );

        return dtoConverter.toDto(updatedLocation);
    }

    /**
     * Удаляет локацию по идентификатору.
     *
     * @param locationId идентификатор локации
     * @return пустой ответ со статусом {@code 204 No Content}
     */
    @DeleteMapping("/{locationId}")
    public ResponseEntity<Void> deleteLocation(
            @PathVariable("locationId") Long locationId
    ) {
        locationService.deleteLocation(locationId);

        return ResponseEntity
                .status(HttpStatus.NO_CONTENT)
                .build();
    }
}
