# 002-Tech-Notes — Технические выводы по реализации

**Дата:** 2026-12-01
**Статус:** Актуально

Этот документ фиксирует технические выводы, сделанные в ходе реализации (в отличие от `001-TIS-init.md`, где зафиксированы архитектурные решения). Обновлять при появлении новых выводов.

## Стек и версии

| Компонент | Выбор | Примечание |
|-----------|-------|------------|
| Backend | Kotlin + Spring Boot 4.1.2 | REST API |
| Frontend | React + Vite (TypeScript) | реестр оборудования (CRUD) |
| БД | PostgreSQL 17 | `docker-compose.yml`, хост-порт 5433 |
| Доступ к данным | **Spring Data JDBC** | без JPA/Hibernate |
| Схема БД | **Liquibase, YAML DSL** | явный контроль схемы |
| Сборка | Gradle 9.9.3, Kotlin DSL | + npm |

## Ключевые выводы

### 1. Версия Spring Boot — 4.1.2

Используется **Spring Boot 4.1.2** (стабильная версия, доступная в используемом реестре зависимостей). При обновлении версий проверять доступность в реестре перед изменением `build.gradle.kts`.

### 2. Сборка через стандартные репозитории

Проект собирается стандартными командами `./gradlew ...` и `npm ...`. Репозитории зависимостей настроены в `settings.gradle.kts`, `build.gradle.kts`, `gradle-wrapper.properties` и `frontend/.npmrc`.

### 3. Изменения API в Spring Boot 4 (по сравнению с 3.x)

- Стартеры переименованы: `spring-boot-starter-web` → `spring-boot-starter-webmvc`.
- Jackson 3 (`tools.jackson.module:jackson-module-kotlin` вместо `com.fasterxml.jackson`).
- `@WebMvcTest` перенесён в новый пакет: `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` (раньше `org.springframework.boot.test.autoconfigure.web.servlet`).
- Стартеры тестов: `spring-boot-starter-webmvc-test`, `spring-boot-starter-data-jdbc-test` и т.п.

### 4. Тестирование

- **Сервис**: чистые unit-тесты с **MockK** (репозиторий мокается).
- **Контроллер**: `MockMvcBuilders.standaloneSetup(EquipmentController(service))` + MockK-мок сервиса. НЕ используется `@WebMvcTest`/`@MockitoBean` — они не нужны и сложнее.
- **Почему не Mockito-матчеры**: `Mockito.any<T>()` возвращает `null`, а Kotlin бросает `NPE: any(...) must not be null` для non-null параметров (например `EquipmentRequest`). MockK-мачеры (`any()`, `eq()`) null-safe для Kotlin.

### 5. Доменная модель

- `Equipment(id, name, type: EquipmentType, inventoryNumber)` — Kotlin data class.
- `EquipmentType`: LATHE / MILLING / DRILLING / GRINDING (коды; русские названия мапит фронт).
- Spring Data JDBC мапит camelCase → snake_case (`inventoryNumber` → `inventory_number`).
- CRUD: GET list / GET by id / POST / PUT / DELETE `/api/equipment`. Удаление включено (полный CRUD).

### 6. Порт PostgreSQL — 5433 (особенность окружения)

docker-compose публикует PostgreSQL на хост-порт **5433** (а не 5432), т.к. на этой машине порт 5432 занят другим локальным PostgreSQL. Дефолтный `DB_URL` в `application.yml` — `jdbc:postgresql://localhost:5433/tech_item_service`. Запуск БД: `docker compose up -d`.

### 7. Liquibase: include-файлы указывать полным classpath-путём

В `db.changelog-master.yaml` включённый файл указывается как `file: db/changelog/001-create-equipment.yaml` (относительно корня classpath). Короткий путь `001-create-equipment.yaml` (относительно файла changelog) НЕ резолвится — `ChangeLogParseException: The file ... was not found in the configured search path`.

### 8. Сквозная проверка (sprint 1, full-stack)

Подтверждено: PostgreSQL 17 (docker:5433) + backend Spring Boot (:8080) + frontend Vite (:5173). CRUD через API: POST→201, GET→200, PUT→200, DELETE→204, валидация пустых полей→400, несуществующий id→404. Frontend проксирует `/api` → backend (`vite.config.ts`).

## Связанные документы

- `docs/decisions/001-TIS-init.md` — архитектурные решения (стек, роли, seam под auth).