package dev.tikhonov.eventmanager.location;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Репозиторий Spring Data JPA для таблицы {@code locations}.
 * Предоставляет стандартные операции чтения, сохранения и удаления {@link LocationEntity}.
 */
public interface LocationJpaRepository extends JpaRepository<LocationEntity, Long> {

    /**
     * Удаляет строку локации по идентификатору одним {@code DELETE}.
     * Не выполняет повторную загрузку сущности.
     *
     * @param locationId идентификатор локации
     * @return число удалённых строк: {@code 1}, если запись была, иначе {@code 0}
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from LocationEntity location where location.id = :locationId")
    int deleteLocationById(@Param("locationId") Long locationId);
}
