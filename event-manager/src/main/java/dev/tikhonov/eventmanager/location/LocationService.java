package dev.tikhonov.eventmanager.location;

import dev.tikhonov.eventmanager.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Сервисный слой домена локаций.
 * Содержит бизнес-операции CRUD и работает только с доменной моделью {@link Location}.
 */
@Service
public class LocationService {

    private final LocationRepository locationRepository;

    /**
     * Создаёт сервис с репозиторием локаций.
     *
     * @param locationRepository репозиторий доменных моделей локаций
     */
    public LocationService(LocationRepository locationRepository) {
        this.locationRepository = locationRepository;
    }

    /**
     * Возвращает все локации из хранилища.
     *
     * @return список доменных моделей локаций
     */
    public List<Location> getAllLocations() {
        return locationRepository.findAll();
    }

    /**
     * Возвращает локацию по идентификатору.
     *
     * @param locationId идентификатор локации
     * @return доменная модель найденной локации
     * @throws ResourceNotFoundException если локация с указанным id отсутствует
     */
    public Location getLocationById(Long locationId) {
        return findById(locationId);
    }

    /**
     * Создаёт локацию. Идентификатор из входной модели игнорируется:
     * новая запись сохраняется без заранее заданного id.
     *
     * @param locationToCreate данные новой локации
     * @return сохранённая локация с присвоенным идентификатором
     */
    @Transactional
    public Location createLocation(Location locationToCreate) {
        var locationToSave = new Location(
                null,
                locationToCreate.name(),
                locationToCreate.address(),
                locationToCreate.capacity(),
                locationToCreate.description()
        );

        return locationRepository.save(locationToSave);
    }

    /**
     * Обновляет поля существующей локации.
     * Запись загружается один раз, новые поля пишутся в найденную локацию,
     * после чего сохраняется та же запись.
     *
     * @param locationId       идентификатор локации
     * @param locationToUpdate новые значения полей
     * @return обновлённая доменная модель
     * @throws ResourceNotFoundException если локация с указанным id отсутствует
     */
    @Transactional
    public Location updateLocation(Long locationId, Location locationToUpdate) {
        var updatedLocation = new Location(
                locationId,
                locationToUpdate.name(),
                locationToUpdate.address(),
                locationToUpdate.capacity(),
                locationToUpdate.description()
        );

        return locationRepository.update(updatedLocation)
                .orElseThrow(() -> locationNotFound(locationId));
    }

    /**
     * Удаляет локацию по идентификатору.
     * Запись загружается один раз и затем удаляется.
     * Если строки нет при загрузке или она исчезла к моменту удаления,
     * операция завершается тем же отказом, что и обычный поиск отсутствующей локации.
     *
     * @param locationId идентификатор локации
     * @throws ResourceNotFoundException если локация с указанным id отсутствует
     */
    @Transactional
    public void deleteLocation(Long locationId) {
        Location location = findById(locationId);

        if (!locationRepository.delete(location)) {
            throw locationNotFound(locationId);
        }
    }

    /**
     * Ищет локацию по идентификатору.
     *
     * @param locationId идентификатор локации
     * @return найденная доменная модель
     * @throws ResourceNotFoundException если локация с указанным id отсутствует
     */
    private Location findById(Long locationId) {
        return locationRepository.findById(locationId)
                .orElseThrow(() -> locationNotFound(locationId));
    }

    /**
     * Создаёт исключение об отсутствии локации с указанным идентификатором.
     *
     * @param locationId идентификатор, который не найден
     * @return исключение {@link ResourceNotFoundException} с текстом ошибки
     */
    private ResourceNotFoundException locationNotFound(Long locationId) {
        return new ResourceNotFoundException(
                "Не найдена локация по id=%s".formatted(locationId)
        );
    }
}
