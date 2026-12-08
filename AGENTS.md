# AGENTS.md — Руководство для ИИ-агента

Этот файл — краткий онбординг для ИИ-агента, работающего с репозиторием `tech-item-service`. Он содержит минимум, необходимый для работы, и **ссылается на детальную документацию**, чтобы не дублировать её.

## Проект

Информационная система учёта и планирования технического обслуживания оборудования (студенческий проект).

- **Задачи и user stories:** `extra/Backlog.md` (5 спринтов).
- **Статус и прогресс:** `README.md`.
- **Стек и структура:** `DEVELOP.md`; **архитектура** — `docs/ARCH.md`; **интерфейс серверной части (REST API)** — `docs/API.md`.

> Принцип: проект студенческий — **не усложняй реализацию**. Не добавляй функциональность, абстракции или зависимости сверх того, что закрывает требования, без явного запроса. Спринты реализуются последовательно, один проект.

## Технологический стек

| Слой | Технология |
|------|-----------|
| Backend | Kotlin + Spring Boot 4.1.2 (REST API) |
| Данные | Spring Data JDBC (без JPA/Hibernate) + Liquibase (YAML) |
| Frontend | React + Vite + TypeScript |
| БД | PostgreSQL 17 (docker, хост-порт **5433**) |
| Сборка | Gradle 9.9.3 (wrapper, Kotlin DSL) + npm |

## Структура

- `backend/` — Spring Boot приложение.
- `frontend/` — React приложение (реестр оборудования, CRUD).
- `docker-compose.yml` — PostgreSQL.
- `docs/ARCH.md` — архитектура проекта.
- `docs/API.md` — интерфейс серверной части (REST API).
- `docs/decisions/` — решения и тех-заметки.

## Команды (быстрый старт)

```bash
# PostgreSQL (из корня)
docker compose up -d        # старт БД
docker compose stop         # остановка БД

# Backend
cd backend
./gradlew test              # сборка + тесты
./gradlew bootRun           # запуск на http://localhost:8080

# Frontend
cd frontend
npm install                 # зависимости
npm run dev                 # dev-сервер на http://localhost:5173
npm run build               # type-check + прод-сборка
```

Подробнее (порядок запуска/остановки, окружение) — в `DEVELOP.md`.

## Критично знать (грабли окружения и API)

1. **Репозитории зависимостей.** Gradle и npm настроены на стандартные репозитории (Maven Central, plugins.gradle.org, npmjs.org). Конфигурация уже в проекте — обычные команды `./gradlew ...` и `npm ...` работают без дополнительных действий. Не менять `settings.gradle.kts`/`build.gradle.kts`/`.npmrc` без необходимости.

2. **Порт БД — 5433, а не 5432.** Дефолтный `DB_URL`: `jdbc:postgresql://localhost:5433/tech_item_service`. См. `002-Tech-Notes.md`, раздел 6.

3. **Spring Boot 4 — изменения API** (отличие от 3.x):
   - Стартеры: `spring-boot-starter-webmvc` (не `web`); тестовые — `spring-boot-starter-webmvc-test` и т.п.
   - Jackson 3: `tools.jackson.module:jackson-module-kotlin`.
   - `@WebMvcTest` в пакете `org.springframework.boot.webmvc.test.autoconfigure`.
   См. `002-Tech-Notes.md`, раздел 3.

4. **Liquibase: include полным classpath-путём.** Новый changelog-файл добавлять как `file: db/changelog/NNN-xxx.yaml` (короткий путь не резолвится). См. `002-Tech-Notes.md`, раздел 7.

5. **Spring Data JDBC** мапит camelCase → snake_case (`inventoryNumber` → `inventory_number`).

## Тестирование

- **Сервисы:** чистые unit-тесты с **MockK** (репозиторий мокается).
- **Контроллеры:** `MockMvcBuilders.standaloneSetup(Controller(service))` + MockK-мок. НЕ использовать `@WebMvcTest`/`@MockitoBean`.
- **Почему не Mockito-матчеры:** `Mockito.any<T>()` возвращает `null` → Kotlin-`NPE: any(...) must not be null` для non-null параметров.
- **Оформление тестов:** `@DisplayName("...")` на русском, имя метода на английском (BDD-стиль), например `shouldReturnListWhen...`.

См. `002-Tech-Notes.md`, раздел 4.

## Роли пользователей

Роли реализованы как **переключатель на фронте** (без полноценного auth), с заложенным seam под будущий Spring Security:

- **Backend:** роль читать через единый `CurrentUserProvider` (сейчас — из заголовка `X-Role`), а не напрямую в каждом месте.
- **Frontend:** роль хранится централизованно (state/context).

См. `docs/decisions/001-TIS-init.md` (раздел «Роли»).

## Индекс решений

- `docs/decisions/001-TIS-init.md` — стек, роли, seam под auth.
- `docs/decisions/002-Tech-Notes.md` — технические выводы (Spring Boot 4.1.2, порт 5433, Liquibase, тесты).
- `docs/decisions/003-Sprint-1.md` — результаты спринта 1 (user stories и их покрытие).
- `docs/decisions/004-Sprint-2.md` — результаты спринта 2 (поиск, фильтрация, планирование ТО).
- `docs/decisions/005-Sprint-3.md` — результаты спринта 3 (автоопределение ближайших/просроченных сроков ТО).
- `docs/decisions/006-Sprint-4.md` — результаты спринта 4 (регистрация выполненного ТО + история обслуживания).

## Актуальность документации

Выполняя очередную задачу, агент должен **убедиться в актуальности всей документации проекта** и при необходимости обновить её (README, DEVELOP, ARCH, API, decision-документы). Документация считается устаревшей, если расходится с фактическим состоянием кода, API или статусом спринтов.

## Definition of Done

Изменение считается готовым, когда:
1. Задача из `extra/Backlog.md` закрыта в рамках спринта.
2. Код собирается и тесты зелёные: `./gradlew test` (backend), `npm run build` (frontend).
3. При изменении схемы — Liquibase-миграция корректно применяется.
4. При изменении поведения — критерии приёмки user story выполнены.
5. Документация (`README.md`, `docs/ARCH.md`, `docs/API.md`, `DEVELOP.md`, decision-документы) актуальна и отражает внесённые изменения.