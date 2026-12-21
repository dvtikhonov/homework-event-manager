# Event Manager Platform

Учебный стартовый репозиторий для выпускного проекта по Java Backend.

Внутри уже подготовлены базовая Maven-структура, стартовая конфигурация Spring Boot,
`Docker Compose` для инфраструктуры и OpenAPI-контракты. Это позволяет быстрее
перейти к бизнес-логике, API и архитектуре сервиса.

## Документация

- [Общий маршрут](docs/general-guide.md)
- [Итерация 1: фундамент и локации](docs/dev-iterations/iteration-1.md)
- [Подсказки к итерации 1](docs/hints/iteration-1.md)
- [Тесты и примеры запуска](docs/testing.md)
- [OpenAPI event-manager](docs/openapi/event-manager-openapi.yaml)
- [OpenAPI event-notificator](docs/openapi/event-notificator-openapi.yaml)
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- API локаций: `http://localhost:8080/locations`

## Что есть в репозитории

- `event-manager/` — стартовый модуль сервиса на Spring Boot.
- `infra/` — compose-файлы для локального подъема PostgreSQL, Kafka и Redis.
- [`event-manager/src/main/resources/static/openapi/event-manager-openapi.yaml`](event-manager/src/main/resources/static/openapi/event-manager-openapi.yaml) — рабочий контракт API сервиса `event-manager`. Swagger UI читает его по `/openapi/event-manager-openapi.yaml`. Копия для чтения лежит в [`docs/openapi/event-manager-openapi.yaml`](docs/openapi/event-manager-openapi.yaml).
- [`docs/openapi/event-notificator-openapi.yaml`](docs/openapi/event-notificator-openapi.yaml) — контракт API сервиса `event-notificator`.
- [`docs/general-guide.md`](docs/general-guide.md) — общий маршрут по проекту.
- [`docs/dev-iterations/iteration-1.md`](docs/dev-iterations/iteration-1.md) — постановка итерации 1.
- [`docs/hints/iteration-1.md`](docs/hints/iteration-1.md) — подсказки к итерации 1.
- [`docs/testing.md`](docs/testing.md) — существующие unit- и интеграционные тесты и примеры запуска.

## Стек проекта

- Java 27
- Spring Boot 4.2
- Spring MVC
- Spring Data JPA
- Spring Security + JWT
- Liquibase
- PostgreSQL
- Kafka
- Redis
- Maven
- Docker Compose
- OpenAPI / Swagger

## Сборка и запуск

Параметры PostgreSQL задаются переменными окружения. Скопируйте `.env.example` в `.env` и укажите свой `POSTGRES_PASSWORD`. Файл `.env` в репозиторий не коммитится.

```bash
cp .env.example .env
docker compose --env-file .env -f infra/docker-compose.base.yml up -d
```

Приложение читает те же переменные: база `event_manager`, пользователь `postgres`, пароль из `POSTGRES_PASSWORD`. Для запуска из IDE задайте эту переменную в конфигурации или положите значения в `.env` в корне проекта.

Сборка всего проекта:

```bash
mvn clean verify
```

Запуск `event-manager`:

```bash
mvn -pl event-manager spring-boot:run
```

Запуск тестов только модуля `event-manager`:

```bash
mvn -pl event-manager test
```

Интеграционные тесты поднимают отдельную PostgreSQL через Testcontainers,
поэтому для полного прогона нужен Docker. Unit-тесты запускаются без Docker.

Только unit-тесты:

```bash
mvn -pl event-manager test -Dtest=dev.tikhonov.eventmanager.unit.**
```

Один класс интеграционных тестов:

```bash
mvn -pl event-manager test -Dtest=LocationControllerIntegrationTest
```

В PowerShell значение `-Dtest=...` лучше брать в кавычки:

```powershell
mvn -pl event-manager test "-Dtest=LocationControllerIntegrationTest"
```

Полный каталог тестов, контур глобального обработчика исключений
и остальные примеры запуска собраны в [`docs/testing.md`](docs/testing.md).
