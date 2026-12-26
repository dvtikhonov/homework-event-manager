# Тесты event-manager

В модуле `event-manager` есть unit-тесты слоёв и интеграционные тесты REST API.
Интеграционные тесты поднимают отдельную PostgreSQL через Testcontainers
и работают с базой `postgres_test`. Рабочая база `event_manager` в этих тестах не используется.

Схема тестовой базы создаётся Liquibase. Hibernate `ddl-auto` остаётся `none`.

## Что нужно для запуска

- JDK 27
- Maven
- Docker: интеграционные тесты стартуют контейнер `postgres:16`

Локальный Compose с PostgreSQL для интеграционных тестов не обязателен.
Он нужен для запуска самого сервиса.

## Как устроены тесты

Unit-тесты лежат в `event-manager/src/test/java/dev/tikhonov/eventmanager/unit/location/`.
`LocationServiceTest` и `LocationRepositoryImplTest` работают на Mockito, без Spring и без базы.
`LocationControllerTest` поднимает срез `@WebMvcTest`: сервис заменён моком, запросы идут через MockMvc.

Интеграционные тесты наследуют `AbstractTest`:

- профиль `test`;
- файл `event-manager/src/test/resources/application-test.properties`;
- полный Spring-контекст и `MockMvc`;
- контейнер PostgreSQL, который стартует один раз на JVM.

`LocationDeleteTest` дополнительно поднимает встроенный сервер на случайном порту,
чтобы проверить параллельные `DELETE` через HTTP-клиент.

## Unit-тесты

| Класс | Что проверяет |
|---|---|
| `LocationControllerTest` | HTTP-пути CRUD `/locations`, статусы, тело ответа, `404` и `400`. Контроллер вызывает сервис один раз. Невалидный запрос до сервиса не доходит. |
| `LocationServiceTest` | Бизнес-правила CRUD без базы. Создание отбрасывает входящий id. Отсутствие локации даёт `ResourceNotFoundException`. Каждая операция вызывает репозиторий нужное число раз. |
| `LocationRepositoryImplTest` | Перевод `Location` ↔ `LocationEntity` и вызовы JPA. Обновление отсутствующей записи не сохраняет данные. Удаление возвращает `true` или `false` по числу затронутых строк. |

## Интеграционные тесты

| Класс | Что проверяет |
|---|---|
| `EventManagerApplicationTests` | Контекст приложения поднимается, контейнер PostgreSQL работает, таблица локаций доступна после миграций Liquibase. |
| `LocationControllerIntegrationTest` | CRUD `/locations` по контракту OpenAPI: `POST` → `201`, `GET`/`PUT` → `200`, `DELETE` → `204`. Id назначает база, клиентский id игнорируется. Изменения сохраняются в тестовой PostgreSQL. |
| `LocationNotFoundTest` | `GET`, `PUT` и `DELETE` несуществующей локации возвращают `404` и `ErrorMessageResponse`. |
| `LocationDeleteTest` | Повторный `DELETE` той же локации даёт `404`. Два параллельных `DELETE` одного id дают статусы `204` и `404`. |
| `LocationConstraintViolationTest` | Слишком длинное имя отклоняется API с `400`. Нарушение ограничения БД мапится в `400` без SQL в `detailedMessage`. |
| `GlobalExceptionHandlerTest` | Контур глобального обработчика исключений REST API. Все ошибки приходят в формате OpenAPI `ErrorMessageResponse { message, detailedMessage, dateTime }`. |
| `GlobalExceptionHandlerInternalErrorTest` | Необработанное исключение сервисного слоя возвращается как `500` и `ErrorMessageResponse`. |

### Контур глобального обработчика исключений

`GlobalExceptionHandlerTest` и `GlobalExceptionHandlerInternalErrorTest` проверяют такие ответы:

| Сценарий | Статус | `message` |
|---|---|---|
| невалидное тело, битый JSON, нечисловой id | `400` | `Некорректный запрос` |
| нет локации | `404` | `Сущность не найдена` |
| неизвестный маршрут | `404` | `Ресурс не найден` |
| неподдерживаемый метод | `405` | `Метод не поддерживается` |
| неверный `Content-Type` | `415` | `Неподдерживаемый тип содержимого` |
| необработанное исключение | `500` | `Внутренняя ошибка сервера` |

Поле `dateTime` проверяется по шаблону `yyyy-MM-ddTHH:mm:ss`.

## Примеры запуска

Все команды ниже выполняются из корня репозитория.

Все тесты модуля `event-manager`:

```bash
mvn -pl event-manager test
```

Сборка и проверка всего проекта, включая тесты:

```bash
mvn clean verify
```

Только unit-тесты, без Docker:

```bash
mvn -pl event-manager test -Dtest=dev.tikhonov.eventmanager.unit.**
```

Только интеграционные тесты CRUD и базы. Нужен Docker:

```bash
mvn -pl event-manager test -Dtest=EventManagerApplicationTests,LocationControllerIntegrationTest,LocationNotFoundTest,LocationDeleteTest,LocationConstraintViolationTest
```

Только контур глобального обработчика исключений. Нужен Docker:

```bash
mvn -pl event-manager test -Dtest=GlobalExceptionHandlerTest,GlobalExceptionHandlerInternalErrorTest
```

Один класс:

```bash
mvn -pl event-manager test -Dtest=LocationControllerIntegrationTest
```

Один метод:

```bash
mvn -pl event-manager test -Dtest=LocationServiceTest#createLocationIgnoresIncomingIdAndSavesNewLocation
```

В PowerShell значение `-Dtest=...` лучше брать в кавычки:

```powershell
mvn -pl event-manager test "-Dtest=LocationControllerIntegrationTest"
```

Отчёты Surefire после запуска лежат в `event-manager/target/surefire-reports/`.

## Запуск из IDE

В IntelliJ IDEA или OpenIDE можно запустить класс или метод через gutter у `@Test`.
Для интеграционных классов Docker должен быть запущен.
Unit-классы из пакета `unit` Docker не требуют.
