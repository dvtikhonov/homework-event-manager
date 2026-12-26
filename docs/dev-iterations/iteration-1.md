# Итерация 1: Фундамент и локации

## Цель итерации

Первая итерация выглядит самой «спокойной» во всем проекте, но именно здесь обычно закладываются либо будущая устойчивость сервиса, либо будущий хаос. Если на старте смешать слои, отдать управление схемой Hibernate и размазать ошибки по контроллерам, дальше каждая новая тема будет не расширять проект, а ломать его все сильнее.

Цель первой итерации — собрать рабочий базовый каркас сервиса `event-manager` и реализовать домен локаций так, чтобы проект можно было уверенно расширять в следующих шагах.

На практике это означает три обязательных результата:

1. приложение стабильно запускается и подключается к PostgreSQL;
2. схема БД управляется через Liquibase, а не через авто-генерацию Hibernate;
3. API локаций из OpenAPI работает по контракту (включая валидацию и формат ошибок).

Если на этой итерации сделать слои и обработку ошибок аккуратно, дальше (JWT, Events, Kafka, Redis) вы будете добавлять функциональность, а не чинить фундамент.

Перед тем как глубоко погружаться в постановку и детали реализации, давайте зафиксируем, что именно вы сделаете на этой итерации.

Первая итерация посвящена тому, чтобы собрать фундамент backend-приложения на Spring Boot. Здесь вы не просто добавляете первые endpoint-ы, а строите базовую архитектуру сервиса, на которую потом лягут безопасность, события, Kafka и кеширование.

На этой итерации вы:

- поднимете базовый сервис на Spring Boot;
- подключите ключевые зависимости: Spring Web, Validation, Spring Data JPA, драйвер PostgreSQL, Liquibase и OpenAPI UI;
- настроите подключение к PostgreSQL и управление схемой только через Liquibase, без `ddl-auto=create/update`;
- реализуете CRUD для домена Locations по контракту из [docs/openapi/event-manager-openapi.yaml](../openapi/event-manager-openapi.yaml);
- выстроите базовую архитектуру `controller -> service -> repository -> entity + dto + mapper`;
- настроите валидацию входных данных и единый формат ошибок `ErrorMessageResponse`;
- проверите, что сервис стартует, миграции применяются, а API корректно отрабатывает и успешные, и негативные сценарии.

Именно этот каркас станет основой для следующих итераций. Если на этом этапе смешать слои, пустить схему БД через автогенерацию или не выровнять формат ошибок, дальше проект начнет быстро усложняться и терять предсказуемость.

Чтобы связать это с реальной реализацией, ориентируйтесь на три схемы ниже.

Сначала посмотрите, как проходит обычный HTTP-запрос по слоям. Это и есть целевая структура, которую вы собираете в этой итерации: контроллер принимает запрос, сервис применяет бизнес-правила, репозиторий работает с БД.

```mermaid
flowchart LR
  Client[HTTP клиент] --> Controller[Контроллер локаций]
  Controller --> Service[Сервис локаций]
  Service --> Repository[Репозиторий локаций]
  Repository --> Db[(PostgreSQL)]
```

Дальше держите в голове модель данных локации. Она простая, но на ней удобно отработать дисциплину разделения DTO, доменной модели и entity.

```mermaid
erDiagram
  LOCATION {
    BIGINT id PK
    STRING name
    STRING address
    INT capacity
    TEXT description
  }
```

И наконец, схема запуска. Она показывает, что при старте сервис сначала применяет миграции Liquibase, и только после этого вы получаете готовую схему в PostgreSQL.

```mermaid
sequenceDiagram
  participant Developer as Разработчик
  participant App as Приложение
  participant Liquibase
  participant PostgreSQL
  Developer->>App: Запуск сервиса
  App->>Liquibase: Инициализация миграций
  Liquibase->>PostgreSQL: Применить changesets
  PostgreSQL-->>Liquibase: Схема готова
  Liquibase-->>App: Миграции завершены
  App-->>Developer: Сервис доступен
```

## Необходимые знания

Здесь не нужен идеальный уровень по всем темам сразу. Для старта достаточно понимать, где в проекте живет HTTP-слой, где работа с БД, где валидация и зачем вообще нужны миграции.

Перед реализацией желательно уверенно понимать:

- базовые аннотации Spring MVC: `@RestController`, `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`;
- основы JPA: `@Entity`, `@Id`, `JpaRepository`;
- как работает `@Valid` и валидационные аннотации из `jakarta.validation`;
- зачем нужны миграции и как подключается Liquibase;
- как запускать сервис через Maven;
- как читать OpenAPI-спецификацию в [docs/openapi/event-manager-openapi.yaml](../openapi/event-manager-openapi.yaml).

## Задание на разработку

В качестве стартового домена в проекте выбраны Locations. Это не случайность: локации достаточно просты, чтобы не перегрузить первую итерацию, и при этом достаточно реалистичны, чтобы на них честно собрать весь сквозной путь запроса — от HTTP и валидации до сервиса, репозитория и PostgreSQL.

В первой итерации реализуйте endpoint-ы Locations из OpenAPI:

- `GET /locations`
- `POST /locations`
- `GET /locations/{locationId}`
- `PUT /locations/{locationId}`
- `DELETE /locations/{locationId}`

Сразу учитывайте ограничения контракта:

- ошибки должны приходить в формате `ErrorMessageResponse { message, detailedMessage, dateTime }`.

Отдельно: правила, завязанные на события и регистрации, не являются обязательной частью этой итерации. В первой итерации для Locations обязательны базовый CRUD, валидация, `404` для несуществующей локации и единый формат ошибок. Ограничения, которые зависят от домена Events, появляются позже, когда в проекте появляется сам этот домен.

Важно держать в голове, что здесь вы строите не просто набор классов под CRUD. На этой итерации вы собираете первый полный вертикальный срез сервиса: контроллер принимает запрос, DTO валидируется, сервис применяет правила, репозиторий работает с БД, а ошибки возвращаются в одном формате. Именно поэтому структура слоев здесь так важна.

Параллельно соберите корректную структуру слоев для домена Location:

- API-модель (`LocationDto`)
- доменная модель (`Location`)
- persistence-модель (`LocationEntity`)
- mapper для переходов между моделями
- сервис с бизнес-правилами
- репозиторий для БД

Если эту декомпозицию аккуратно собрать сейчас, на следующих итерациях вы будете добавлять новые домены и правила на уже понятный каркас, а не переделывать фундамент под каждую новую задачу.

## Рекомендации по реализации

Начинайте в таком порядке: сначала инфраструктура и миграции, потом модель и репозиторий, потом сервис, затем контроллер и обработка ошибок. Это самый стабильный маршрут, он помогает быстро локализовать проблемы.

Если контроллер начинает сам проверять бизнес-правила и напрямую работать с репозиторием, это уже начало архитектурного хаоса. В первой итерации такие границы кажутся мелочью, а в третьей и четвертой именно они начинают решать, насколько проект вообще расширяем.

Для Maven проверьте, что в `event-manager/pom.xml` есть как минимум такие зависимости:

```xml
<dependencies>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc</artifactId>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-liquibase</artifactId>
  </dependency>
  <dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
  </dependency>
  <dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
  </dependency>
</dependencies>
```

В `application.yaml` проверьте, что подключение к БД и Liquibase настроены явно. Имя базы, пользователь и хост совпадают с `infra/docker-compose.base.yml`. Пароль берётся из переменной окружения `POSTGRES_PASSWORD`, без хранения рабочего секрета в репозитории:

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

Перед запуском скопируйте `.env.example` в `.env`, задайте `POSTGRES_PASSWORD` и поднимите PostgreSQL:

```bash
cp .env.example .env
docker compose --env-file .env -f infra/docker-compose.base.yml up -d
```

Почему `ddl-auto: none`: схема должна контролироваться только миграциями, иначе в команде вы получите разные структуры БД на разных машинах.

Если в этот момент у вас не складывается картинка, как должен выглядеть «тонкий» контроллер, ориентируйтесь на минимальный шаблон ниже. Его задача не показать готовое решение, а зафиксировать правильную границу ответственности HTTP-слоя.

Для контроллера и валидации ориентируйтесь на такой шаблон:

```java
@RestController
@RequestMapping("/locations")
public class LocationController {

    @PostMapping
    public ResponseEntity<LocationDto> create(@Valid @RequestBody LocationDto request) {
        // вызов сервиса
        return ResponseEntity.status(HttpStatus.CREATED).body(/* result */);
    }
}
```

Когда ошибки начинают возвращаться вразнобой, почти всегда проблема не в конкретном endpoint-е, а в отсутствии единой точки обработки исключений. Поэтому `@RestControllerAdvice` лучше собрать сразу, а не откладывать «на потом».

Для единой обработки ошибок используйте `@RestControllerAdvice`:

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorMessageResponse> handleValidation(MethodArgumentNotValidException ex) {
        var body = new ErrorMessageResponse("Bad request", ex.getMessage(), LocalDateTime.now());
        return ResponseEntity.badRequest().body(body);
    }
}
```

Сервисный слой держите «толстым», контроллер — «тонким». Валидационные и доменные проверки, которые вы реализуете в этой итерации, держите именно в сервисе.

## Проверка работы сервиса

Смысл проверки первой итерации не в том, чтобы просто «пощелкать Swagger». Вам важно убедиться, что весь собранный каркас работает как единая система: сервис стартует, миграции применяются, API отвечает по контракту, а база и обработка ошибок ведут себя предсказуемо.

1. Скопируйте `.env.example` в `.env`, задайте `POSTGRES_PASSWORD` и поднимите PostgreSQL.
2. Запускайте сервис в первую очередь через IntelliJ IDEA:
   - откройте `EventManagerApplication`;
   - убедитесь, что в конфигурации запуска доступна переменная `POSTGRES_PASSWORD` или файл `.env` в корне проекта;
   - нажмите Run и проверьте, что сервис стартует без ошибок.
3. При желании запускайте через консольный Maven-сценарий, но основной путь проверки оставляйте через IDEA.
4. Откройте Swagger и проверьте, что API доступно: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
5. Пройдите позитивные сценарии для Locations:
   - создать локацию;
   - получить список;
   - получить по id;
   - обновить;
   - удалить локацию.
6. Пройдите негативные сценарии:
   - невалидный request body → `400`;
   - несуществующий `locationId` → `404`;
   - ошибки должны приходить в формате `ErrorMessageResponse`.

Именно на этих проверках чаще всего и всплывают настоящие проблемы первой итерации: забытый `@Valid`, неправильный `change-log`, смешанные слои или разъехавшийся формат ошибок.

7. Проверьте БД вручную (DataGrip/IDEA Database):
   - изменения через API должны отражаться в таблицах;
   - после перезапуска схема не должна пересоздаваться случайным образом.

8. Запустите автотесты модуля. Для интеграционных тестов нужен Docker:
   они поднимают отдельную PostgreSQL `postgres_test` через Testcontainers
   и не используют рабочую базу `event_manager`.

```bash
mvn -pl event-manager test
```

Только unit-тесты слоёв, без Docker:

```bash
mvn -pl event-manager test -Dtest=dev.tikhonov.eventmanager.unit.**
```

Контур глобального обработчика исключений REST API:

```bash
mvn -pl event-manager test -Dtest=GlobalExceptionHandlerTest,GlobalExceptionHandlerInternalErrorTest
```

Полный список классов и остальные примеры запуска собраны в [docs/testing.md](../testing.md).

## Что обычно ломается

- DTO валидируется аннотациями, но в контроллере забыли `@Valid`.
- Логику ограничений положили в контроллер вместо сервиса.
- Liquibase не применился из-за неверного пути `change-log`.
- Ошибки в разных местах возвращаются в разном формате.
- API-модель и entity смешаны, из-за этого начинает течь структура слоев.
