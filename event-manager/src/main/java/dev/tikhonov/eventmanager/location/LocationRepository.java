package dev.tikhonov.eventmanager.location;

import java.util.List;
import java.util.Optional;

/**
 * Репозиторий домена локаций.
 * Принимает и возвращает {@link Location}; перевод и запись {@link LocationEntity}
 * остаются внутри реализации.
 */
public interface LocationRepository {

    /**
     * Возвращает все сохранённые локации.
     *
     * @return список доменных моделей
     */
    List<Location> findAll();

    /**
     * Ищет локацию по идентификатору.
     *
     * @param locationId идентификатор локации
     * @return найденная локация либо пустой {@link Optional}
     */
    Optional<Location> findById(Long locationId);

    /**
     * Сохраняет новую локацию.
     *
     * @param location доменная модель для записи
     * @return сохранённая локация с актуальным идентификатором
     */
    Location save(Location location);

    /**
     * Обновляет уже существующую локацию.
     * Поля записываются в найденную persistence-запись и сохраняется та же запись.
     *
     * @param location доменная модель с идентификатором и новыми значениями полей
     * @return обновлённая локация либо пустой {@link Optional}, если строки уже нет
     */
    Optional<Location> update(Location location);

    /**
     * Удаляет уже найденную локацию.
     *
     * @param location доменная модель удаляемой локации
     * @return {@code true}, если запись была удалена; {@code false}, если строки уже не было
     */
    boolean delete(Location location);
}
