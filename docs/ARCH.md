# ARCH — Архитектура проекта

Информационная система учёта и планирования технического обслуживания оборудования.

## Обзор

Монолитное приложение: **backend** (Kotlin + Spring Boot, REST API) + **frontend** (React + Vite, SPA) + **PostgreSQL**. Frontend общается с backend только по REST через `/api`; backend хранит данные в PostgreSQL, схему ведёт Liquibase.

## Технологический стек

| Слой | Технология |
|------|-----------|
| Backend | Kotlin + Spring Boot 4.1.2 (REST API) |
| Данные | Spring Data JDBC (без JPA/Hibernate) + Liquibase (YAML) |
| Frontend | React + Vite + TypeScript |
| БД | PostgreSQL 17 (docker, хост-порт **5433**) |
| Сборка | Gradle 9.9.3 (wrapper, Kotlin DSL) + npm |

## Структура проекта

```
tech-item-service/
├── backend/            # Kotlin + Spring Boot (REST API), Gradle
├── frontend/           # React + Vite (TypeScript)
├── docker-compose.yml  # PostgreSQL (и, далее, backend/frontend)
└── docs/
    ├── ARCH.md         # этот файл — архитектура
    ├── API.md          # интерфейс серверной части (REST API)
    ├── decisions/      # решения и тех-заметки
    └── Бэклог.md       # техническое задание
```

## Backend

Слои (запрос движется сверху вниз):

```
EquipmentController → EquipmentService → EquipmentRepository (Spring Data JDBC) → PostgreSQL
```

- **Контроллер** (`EquipmentController`) — REST-слой, маппит HTTP-запросы на сервис, валидирует тело запроса (`jakarta.validation`).
- **Сервис** (`EquipmentService`) — бизнес-логика: поиск/фильтрация, CRUD, планирование ТО, **вычисление статуса ТО** на лету. Дата «сегодня» инъектируется (`today`) для тестируемости.
- **Репозиторий** (`EquipmentRepository`) — Spring Data JDBC, мапит camelCase → snake_case (`inventoryNumber` → `inventory_number`).

Доменная модель:

- `Equipment(id, name, type, inventoryNumber, nextMaintenanceDate, maintenanceStatus)` — `maintenanceStatus` transient, вычисляется, **не персистится**.
- `EquipmentType` — LATHE / MILLING / DRILLING / GRINDING (коды; русские названия мапит фронт).
- `MaintenanceStatus` — OK / DUE_SOON / OVERDUE.

Схема БД управляется **Liquibase** (YAML changelog в `db/changelog/`), применяется автоматически при старте приложения.

**Роли:** реализованы как переключатель на фронте (без полноценного auth), с заложенным seam под будущий Spring Security (`CurrentUserProvider` на backend, централизованное состояние роли на frontend). Бэкенд роли не проверяет.

## Frontend

React + Vite (TypeScript), SPA-реестр оборудования (CRUD).

- Компоненты: `EquipmentForm`, `PlanMaintenanceDialog`, `ConfirmDialog`.
- Общение с backend — через `src/api/equipment.ts` (REST по `/api`).
- Dev-сервер Vite проксирует `/api` на backend (`http://localhost:8080`) — см. `vite.config.ts`.
- Роли — переключатель в шапке (см. выше).

## Развёртывание и поток данных

```
PostgreSQL (:5433)  ←  backend Spring Boot (:8080)  ←  frontend Vite (:5173)
```

- `docker-compose.yml` поднимает PostgreSQL 17 на хост-порт **5433**.
- Backend подключается к БД по дефолту `jdbc:postgresql://localhost:5433/tech_item_service` (переопределяется `DB_URL`/`DB_USERNAME`/`DB_PASSWORD`).
- Инструкции по сборке и запуску — в `DEVELOP.md`; интерфейс серверной части — в `docs/API.md`.

## Связанные документы

- `docs/API.md` — интерфейс серверной части (REST API).
- `DEVELOP.md` — сборка и запуск.
- `docs/decisions/001-TIS-init.md` — архитектурные решения (стек, роли, seam под auth).
- `docs/decisions/002-Tech-Notes.md` — технические выводы (Spring Boot 4.1.2, порт 5433, Liquibase, тесты).