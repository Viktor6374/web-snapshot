# Web Snapshot

![Build](https://github.com/viktor6374/web-snapshot/actions/workflows/ci.yml/badge.svg)
![Tests](https://img.shields.io/badge/tests-JUnit%205-brightgreen)
![Coverage](https://img.shields.io/badge/coverage-JaCoCo-blue)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.5-brightgreen)

Распределённая open source система для мониторинга веб-страниц: периодическое снятие HTML-снимков, версионирование контента и сравнение изменений между версиями.

## Возможности

- мониторинг URL с настраиваемым интервалом сканирования;
- асинхронное скачивание страниц и сохранение версий при изменении контента;
- текстовый diff между двумя версиями снимка;
- пауза и возобновление мониторинга;
- отказоустойчивость межсервисных вызовов (Resilience4j);
- метрики Prometheus и CI на GitHub Actions.

Публичный API — **gateway-service** (`:8080`). Внутренние сервисы взаимодействуют по REST.

## Архитектура

```mermaid
flowchart TB
    client[Client / curl / Swagger UI]

    subgraph public [Public layer]
        gateway["gateway-service :8080"]
    end

    subgraph core [Core services]
        snapshot["snapshot-service :8081"]
        fetcher["fetcher-service :8082"]
        diff["diff-service :8083"]
    end

    subgraph data [Data layer]
        postgres[(PostgreSQL)]
    end

    subgraph libs [Shared libraries]
        messaging["messaging-api"]
        resilience["resilience-support"]
    end

    client --> gateway
    gateway --> snapshot
    gateway --> fetcher
    gateway --> diff

    snapshot --> postgres
    snapshot -->|submit job| fetcher
    fetcher -->|complete / fail callback| snapshot
    diff -->|load snapshot content| snapshot

    gateway -.-> messaging
    snapshot -.-> messaging
    fetcher -.-> messaging
    diff -.-> messaging
    gateway -.-> resilience
    snapshot -.-> resilience
    fetcher -.-> resilience
    diff -.-> resilience
```

### Жизненный цикл задачи

```mermaid
stateDiagram-v2
    [*] --> PENDING: create job
    PENDING --> IN_PROGRESS: scheduler claims
    IN_PROGRESS --> ACTIVE: fetch success
    IN_PROGRESS --> FAILED: fetch error
    ACTIVE --> IN_PROGRESS: next scan due
    FAILED --> IN_PROGRESS: retry scheduled
    ACTIVE --> ACTIVE: pause
    note right of ACTIVE
        active=true, nextScanAt updated
    end note
```

### Слои сервиса

```mermaid
flowchart LR
    subgraph infrastructure [Infrastructure]
        web[REST controllers]
        client[REST clients]
        persistence[JPA / Liquibase]
    end

    subgraph application [Application]
        service[Services / schedulers]
    end

    subgraph domain [Domain]
        model[Entities / domain logic]
    end

    web --> service
    service --> model
    service --> client
    service --> persistence
    client --> ports[messaging-api ports]
```

## Технологии

| Категория | Стек |
|-----------|------|
| Язык | Java 21 |
| Framework | Spring Boot 3.4.5 |
| Сборка | Maven (multi-module) |
| БД | PostgreSQL 16 |
| Миграции | Liquibase |
| HTTP-клиент | Spring RestClient, Java HttpClient |
| API-документация | springdoc OpenAPI 3 |
| Отказоустойчивость | Resilience4j |
| Метрики | Micrometer + Prometheus |
| Diff | java-diff-utils |
| Тесты | JUnit 5, Mockito, Spring Boot Test |
| Покрытие | JaCoCo |
| CI | GitHub Actions |
| Контейнеризация | Docker, Docker Compose |

## Сервисы

### gateway-service (`:8080`)

Публичный API-шлюз. Проксирует запросы к snapshot-, fetcher- и diff-service.

- Swagger UI: http://localhost:8080/swagger-ui.html
- Actuator: http://localhost:8080/actuator

### snapshot-service (`:8081`)

Хранение задач мониторинга и версий снимков, планировщик (`@Scheduled`).

- PostgreSQL + Liquibase
- Атомарный захват задач (`SELECT … FOR UPDATE SKIP LOCKED`)
- SHA-256 дедупликация контента
- Статусы: `PENDING`, `IN_PROGRESS`, `ACTIVE`, `FAILED`

### fetcher-service (`:8082`)

Асинхронное скачивание веб-страниц.

- `ThreadPoolExecutor` для очереди задач
- Bulkhead для ограничения параллельных внешних HTTP-запросов
- Callback в snapshot-service (`/complete`, `/fail`)

### diff-service (`:8083`)

Сравнение двух версий снимка (текстовый diff).

### Библиотеки

| Модуль | Назначение |
|--------|------------|
| `messaging-api` | DTO и порты (`SnapshotPort`, `FetcherPort`, `DiffPort`) |
| `resilience-support` | `ResilienceCallExecutor`, структурированное логирование отказов |

## Быстрый старт (Docker Compose)

**Требования:** Docker 24+, Docker Compose v2.

```bash
git clone https://github.com/viktor6374/web-snapshot.git
cd web-snapshot
docker compose up --build
```

| Сервис | URL |
|--------|-----|
| Gateway API | http://localhost:8080 |
| Snapshot | http://localhost:8081 |
| Fetcher | http://localhost:8082 |
| Diff | http://localhost:8083 |
| PostgreSQL | localhost:5432 |

Остановка:

```bash
docker compose down        # сохранить данные
docker compose down -v     # удалить volume
```

## Запуск без Docker

**Требования:** Java 21, Maven 3.9+ (или `./mvnw`), PostgreSQL 16.

### База данных

```bash
createdb web_snapshot
createuser websnapshot --pwprompt   # пароль: websnapshot
```

Или только PostgreSQL через Compose:

```bash
docker compose up postgres -d
```

### Сборка

```bash
./mvnw clean verify
```

HTML-отчёт покрытия: `coverage-report/target/site/jacoco-aggregate/index.html`

### Запуск сервисов

```bash
./mvnw -pl services/snapshot-service spring-boot:run
./mvnw -pl services/fetcher-service spring-boot:run
./mvnw -pl services/diff-service spring-boot:run
./mvnw -pl services/gateway-service spring-boot:run
```

## Примеры API

Базовый URL: `http://localhost:8080/api/v1`

### Создать задачу мониторинга

```bash
curl -s -X POST http://localhost:8080/api/v1/snapshots \
  -H 'Content-Type: application/json' \
  -d '{
    "url": "https://example.com",
    "scanInterval": "PT1H"
  }'
```

`scanInterval` — ISO-8601 duration (`PT5M`, `PT1H`, `P1D`). По умолчанию: `PT1H`.

### Получить задачу

```bash
curl -s http://localhost:8080/api/v1/snapshots/{jobId}
```

### Список версий

```bash
curl -s http://localhost:8080/api/v1/snapshots/{jobId}/versions
```

### Пауза / возобновление

```bash
curl -s -X POST http://localhost:8080/api/v1/snapshots/{jobId}/pause
curl -s -X POST http://localhost:8080/api/v1/snapshots/{jobId}/resume
```

### Сравнить две версии

```bash
curl -s "http://localhost:8080/api/v1/diff?leftVersionId={uuid}&rightVersionId={uuid}"
```

### Разовый захват страницы

```bash
curl -s -X POST http://localhost:8080/api/v1/captures \
  -H 'Content-Type: application/json' \
  -d '{"url": "https://example.com"}'
```

## Мониторинг

### Actuator

| Endpoint | Описание |
|----------|----------|
| `/actuator/health` | Health check |
| `/actuator/info` | Информация о приложении |
| `/actuator/prometheus` | Метрики Prometheus |

```bash
curl -s http://localhost:8080/actuator/prometheus | grep snapshot_jobs
```

### Структурированные логи отказов

```
event=remote_call_failed service=... url=... attempts=... reason=...
```

### Восстановление зависших задач

`snapshot-service` переводит в `FAILED` задачи в статусе `IN_PROGRESS`, не обновлявшиеся дольше `app.dispatcher.in-progress-timeout` (по умолчанию 30 минут).

## Метрики

| Метрика | Сервис | Описание |
|---------|--------|----------|
| `snapshot_jobs_created_total` | snapshot | Создано задач |
| `snapshot_jobs_completed_total` | snapshot | Успешно обработано |
| `snapshot_jobs_failed_total` | snapshot | Ошибок обработки |
| `snapshot_jobs_active` | snapshot | Задач в статусе IN_PROGRESS |
| `fetcher_jobs_completed_total` | fetcher | Успешно обработано |
| `fetcher_jobs_failed_total` | fetcher | Ошибок обработки |
| `fetcher_download_duration_seconds` | fetcher | Время скачивания |
| `fetcher_queue_size` | fetcher | Размер очереди |
| `diff_compute_duration_seconds` | diff | Время вычисления diff |

Дополнительно экспортируются метрики Resilience4j (`circuitbreaker`, `retry`, `timelimiter`, `bulkhead`).

## Структура проекта

```
web-snapshot/
├── .github/workflows/ci.yml
├── coverage-report/
├── deploy/docker/
├── docker-compose.yml
├── libs/
│   ├── messaging-api/
│   └── resilience-support/
├── services/
│   ├── gateway-service/
│   ├── snapshot-service/
│   ├── fetcher-service/
│   └── diff-service/
└── pom.xml
```

Каждый сервис организован по hexagonal architecture: `domain` → `application` → `infrastructure`.

## CI/CD

Workflow `.github/workflows/ci.yml`:

- триггеры: `push`, `pull_request`;
- Java 21 (Temurin), кеш Maven;
- `./mvnw verify` — сборка, тесты, JaCoCo;
- артефакты: test reports, HTML coverage report.

## Architecture Decisions

### Микросервисы

Каждый сервис отвечает за одну область: API-шлюз, хранение, скачивание, diff. Это позволяет масштабировать fetcher отдельно от остальных компонентов и изолировать сбои.

### REST

Синхронный REST не требует брокера сообщений, прост в отладке (curl, Swagger) и достаточен для текущей нагрузки.

### Порты вместо прямых HTTP-зависимостей

`messaging-api` определяет порты и DTO без Spring. REST-клиенты — одна из возможных реализаций; транспорт можно заменить (например, на очередь сообщений) без изменений в `application` и `domain`.

### ThreadPoolExecutor

Явный пул потоков с настраиваемой очередью для асинхронной обработки fetch-задач. Размер очереди доступен в метриках (`fetcher_queue_size`).

### PostgreSQL

Реляционная модель для задач и версий, транзакционный захват через `FOR UPDATE SKIP LOCKED`.

### Liquibase

Версионируемые миграции в репозитории, автоматическое применение при старте.

## Roadmap

- Event-driven транспорт (Kafka) через адаптеры портов
- Kubernetes-манифесты
- Централизованный сбор логов
- Grafana-дашборды
- Rate limiting на gateway
- Аутентификация API
- S3-совместимое хранилище для крупных снимков

## Лицензия

[MIT License](LICENSE)
