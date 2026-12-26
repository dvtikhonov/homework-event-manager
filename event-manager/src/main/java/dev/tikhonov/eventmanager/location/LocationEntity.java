package dev.tikhonov.eventmanager.location;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * JPA-сущность локации, отображаемая на таблицу {@code locations}.
 */
@Entity
@Table(name = "locations")
public class LocationEntity {

    /** Первичный ключ, генерируется базой данных. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Название локации. */
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    /** Адрес локации. */
    @Column(name = "address", nullable = false, length = 500)
    private String address;

    /** Вместимость локации. */
    @Column(name = "capacity", nullable = false)
    private Integer capacity;

    /** Необязательное описание локации. */
    @Column(name = "description")
    private String description;

    /**
     * Конструктор без аргументов, необходимый JPA.
     */
    public LocationEntity() {
    }

    /**
     * Создаёт сущность со всеми полями.
     *
     * @param id          идентификатор локации, может быть {@code null} для новой записи
     * @param name        название локации
     * @param address     адрес локации
     * @param capacity    вместимость локации
     * @param description описание локации, может быть {@code null}
     */
    public LocationEntity(
            Long id,
            String name,
            String address,
            Integer capacity,
            String description
    ) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.capacity = capacity;
        this.description = description;
    }

    /**
     * Возвращает идентификатор локации.
     *
     * @return идентификатор или {@code null}, если запись ещё не сохранена
     */
    public Long getId() {
        return id;
    }

    /**
     * Устанавливает идентификатор локации.
     *
     * @param id идентификатор локации
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Возвращает название локации.
     *
     * @return название локации
     */
    public String getName() {
        return name;
    }

    /**
     * Устанавливает название локации.
     *
     * @param name название локации
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Возвращает адрес локации.
     *
     * @return адрес локации
     */
    public String getAddress() {
        return address;
    }

    /**
     * Устанавливает адрес локации.
     *
     * @param address адрес локации
     */
    public void setAddress(String address) {
        this.address = address;
    }

    /**
     * Возвращает вместимость локации.
     *
     * @return вместимость локации
     */
    public Integer getCapacity() {
        return capacity;
    }

    /**
     * Устанавливает вместимость локации.
     *
     * @param capacity вместимость локации
     */
    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    /**
     * Возвращает описание локации.
     *
     * @return описание или {@code null}, если описание не задано
     */
    public String getDescription() {
        return description;
    }

    /**
     * Устанавливает описание локации.
     *
     * @param description описание локации, может быть {@code null}
     */
    public void setDescription(String description) {
        this.description = description;
    }
}
