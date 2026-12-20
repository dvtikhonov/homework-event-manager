# Подсказки: Итерация 1

## Валидация входных данных

На этой итерации лучше сразу привыкнуть к нормальной валидации request DTO. Это мелочь только на старте: если оставить валидацию «на потом», дальше ошибки начнут просачиваться в сервисный слой и отладка станет заметно дольше.

Для `LocationDto` используйте аннотации `jakarta.validation`, а в контроллере обязательно добавляйте `@Valid` на `@RequestBody`. Перед тем как фиксировать ограничения на поля, сверяйтесь с [docs/openapi/event-manager-openapi.yaml](../openapi/event-manager-openapi.yaml): контракт важнее локального примера в подсказках.

```java
public record LocationDto(
        @NotBlank(message = "Name cannot be empty")
        String name,

        @NotBlank(message = "Address cannot be empty")
        String address,

        @Min(value = 5, message = "Capacity must be greater than or equal to 5")
        int capacity,

        String description
) {}
```

Если вы придерживаетесь схемы `LocationDto <-> Location <-> LocationEntity`, не тяните DTO дальше HTTP-слоя. Контроллер может принять DTO, но на границе слоя лучше сразу перевести его в доменную модель и дальше работать уже с ней.

```java
@PostMapping("/locations")
public ResponseEntity<LocationDto> create(
        @Valid @RequestBody LocationDto request
) {
    Location created = locationService.create(
            locationMapper.toDomain(request)
    );

    return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(locationMapper.toDto(created));
}
```

## Разделение моделей по слоям

Если в первой итерации начать отдавать `LocationEntity` напрямую из контроллера, во второй и третьей итерациях это почти гарантированно выстрелит в ногу. Поэтому лучше сразу держать чистую схему:

```text
LocationDto <-> Location <-> LocationEntity
```

Минимальный mapper должен закрывать обе границы: `dto <-> domain` и `domain <-> entity`.

```java
@Component
public class LocationMapper {

    public Location toDomain(LocationDto dto) {
        return new Location(
                null,
                dto.name(),
                dto.address(),
                dto.capacity(),
                dto.description()
        );
    }

    public LocationDto toDto(Location domain) {
        return new LocationDto(
                domain.name(),
                domain.address(),
                domain.capacity(),
                domain.description()
        );
    }

    public LocationEntity toEntity(Location domain) {
        return new LocationEntity(
                domain.id(),
                domain.name(),
                domain.address(),
                domain.capacity(),
                domain.description()
        );
    }

    public Location toDomain(LocationEntity entity) {
        return new Location(
                entity.getId(),
                entity.getName(),
                entity.getAddress(),
                entity.getCapacity(),
                entity.getDescription()
        );
    }
}
```

## Liquibase и первая SQL-миграция

На первой итерации важно сразу зафиксировать простое правило: схема БД создается не через Hibernate `ddl-auto`, а через Liquibase. Иначе у вас очень быстро появятся «случайно разные» базы на разных машинах, и отладка начнет съедать время не на коде, а на расхождении схем.

Минимальная настройка в `application.yaml` обычно выглядит так. Параметры БД совпадают с Compose: база `event_manager`, пользователь `postgres`, порт `5432`. Пароль читается из `POSTGRES_PASSWORD`:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://${POSTGRES_HOST:localhost}:${POSTGRES_PORT:5432}/${POSTGRES_DB:event_manager}
    username: ${POSTGRES_USER:postgres}
    password: ${POSTGRES_PASSWORD}
  liquibase:
    change-log: classpath:db/changelog/changelog-master.yaml
  jpa:
    hibernate:
      ddl-auto: none
```

Локальные значения удобно держать в `.env`, скопированном из `.env.example`. Этот файл не должен попадать в репозиторий.

Здесь важны две вещи:

- Liquibase должен явно знать, где лежит master changelog;
- `ddl-auto: none` выключает автогенерацию схемы Hibernate, чтобы единственным источником правды по структуре БД оставались миграции.

Сам `changelog-master.yaml` может быть минимальным и просто подключать SQL-файл с changeset-ом:

```yaml
databaseChangeLog:
  - include:
      file: changesets/V001__create_locations.sql
      relativeToChangelogFile: true
```

Если структура каталогов еще не собрана, удобно держать ее так:

```text
src/main/resources/db/changelog/changelog-master.yaml
src/main/resources/db/changelog/changesets/V001__create_locations.sql
```

Для первой таблицы `locations` достаточно SQL migration в формате Liquibase formatted SQL:

```sql
--liquibase formatted sql

--changeset student:V001_create_locations
CREATE TABLE locations (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    address VARCHAR(500) NOT NULL,
    capacity INTEGER NOT NULL CHECK (capacity >= 5),
    description TEXT
);
--rollback DROP TABLE locations;
```

Почему этот пример полезен именно на старте:

- таблица сразу отражает домен первой итерации;
- миграция написана на SQL, а не прячется за ORM-магией;
- ограничение по `capacity` видно и в БД, и в API-контракте, но основную валидацию пользовательского ввода вы все равно держите на уровне DTO и OpenAPI.

Если Liquibase «как будто не работает», чаще всего проблема одна из этих:

- неверный путь в `spring.liquibase.change-log`;
- SQL-файл не попал в `src/main/resources`;
- забыли выключить `ddl-auto`, и Hibernate начал создавать схему сам;
- changeset уже был применен, а вы попытались переписать тот же файл вместо создания новой миграции.

## Глобальная обработка исключений

Сделайте `@RestControllerAdvice` сразу на этой итерации. Это позволит с первых endpoint-ов держать единый формат ошибок и не расползаться по разным response-структурам.

Формат ошибки по контракту:

```text
ErrorMessageResponse { message, detailedMessage, dateTime }
```

Минимальные обработчики, которые обычно нужны в итерации 1:

- `MethodArgumentNotValidException` → `400`
- ваш `NotFound` (или `EntityNotFoundException`) → `404`
- fallback `Exception` → `500`

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorMessageResponse> handleValidation(
            MethodArgumentNotValidException ex
    ) {
        var body = new ErrorMessageResponse(
                "Bad request",
                ex.getMessage(),
                LocalDateTime.now()
        );
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorMessageResponse> handleNotFound(
            EntityNotFoundException ex
    ) {
        var body = new ErrorMessageResponse(
                "Not found",
                ex.getMessage(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorMessageResponse> handleUnexpected(
            Exception ex
    ) {
        var body = new ErrorMessageResponse(
                "Internal server error",
                ex.getMessage(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(body);
    }
}
```
