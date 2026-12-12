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
```
Техзадание и user stories — `extra/Backlog.md`.

## Backend

Слои (запрос движется сверху вниз):

```
EquipmentController → EquipmentService → EquipmentRepository (Spring Data JDBC) → PostgreSQL
```

- **Контроллер** (`EquipmentController`) — REST-слой, маппит HTTP-запросы на сервис, валидирует тело запроса (`jakarta.validation`).
- **Сервис** (`EquipmentService`) — бизнес-логика: поиск/фильтрация, **сортировка**, CRUD, планирование ТО, **вычисление статуса ТО** на лету, **регистрация выполненного ТО и история обслуживания**. При регистрации выполненного ТО, если `nextMaintenanceDate` наступила/просрочена (≤ сегодня), она сбрасывается в `null`. Сортировка — in-memory (по `NAME`/`TYPE`/`INVENTORY_NUMBER`/`NEXT_MAINTENANCE_DATE`/`MAINTENANCE_STATUS`); по умолчанию — по возрастанию `id`. Дата «сегодня» инъектируется (`today`) для тестируемости.
- **Репозитории** (`EquipmentRepository`, `MaintenanceRecordRepository`) — Spring Data JDBC, мапят camelCase → snake_case (`inventoryNumber` → `inventory_number`, `maintenanceDate` → `maintenance_date`).

**Логирование запросов/ответов:** `RequestLoggingFilter` (`ru.tis`, servlet-фильтр) логирует входящий HTTP-запрос (метод, путь, тело) **до** бизнес-логики и исходящий ответ (статус, длительность, тело) **в конце** — как при успехе, так и при ошибке. Тело ответа кэшируется через `ContentCachingResponseWrapper`; тело запроса читается фильтром заранее и отдаётся обработчику через обёртку с повторяемым чтением (`RepeatableReadRequestWrapper`).

Доменная модель:

- `Equipment(id, name, type, inventoryNumber, nextMaintenanceDate, maintenanceStatus)` — `maintenanceStatus` transient, вычисляется, **не персистится**.
- `MaintenanceRecord(id, equipmentId, maintenanceDate, description)` — запись о выполненном ТО, привязана к оборудованию.
- `AppUser(id, username, passwordHash, role)` — пользователь системы (таблица `app_user`).
- `EquipmentType` — LATHE / MILLING / DRILLING / GRINDING (коды; русские названия мапит фронт).
- `MaintenanceStatus` — OK / DUE_SOON / OVERDUE.

Схема БД управляется **Liquibase** (YAML changelog в `db/changelog/`), применяется автоматически при старте приложения.

### Авторизация и разграничение доступа (с пятого спринта)

Авторизация — **Spring Security** (серверная сессия, form-login, пароли BCrypt). Пакет `ru.tis.auth`:

- `SecurityConfig` — `SecurityFilterChain`: CSRF отключён, вход на `/api/login`, выход на `/api/logout`, `401`/`403` возвращаются как JSON. **Матрица доступа задана централизованно** через `requestMatchers(...).hasRole(...)` — см. `docs/API.md`.
- `AppUserDetailsService` — загрузка пользователя из БД, authority `ROLE_<role>`.
- `CurrentUserProvider` — единая точка чтения текущего пользователя (username + роль) из аутентифицированного principal. Ранее задокументированный seam (роль из заголовка) заменён на чтение из Spring Security.
- `AuthController` — `GET /api/auth/me` возвращает `{ username, role }` для восстановления роли фронтом после перезагрузки.

**Вспомогательный инструмент:** `ru.tis.tools.PasswordHashGenerator` (`main`, запускается отдельно через Gradle-задачу `generatePasswordHash`) — генерирует BCrypt-хэш пароля для ручного добавления пользователей.

**Сводка о состоянии ТО:** `EquipmentService.getSummary()` + `GET /api/equipment/summary` (доступ — MANAGER) считает `EquipmentSummary` в памяти по тем же правилам статусов, что и реестр.

> **Замечание:** в проекте две `main`-функции (приложение и `PasswordHashGenerator`), поэтому `mainClass` Spring Boot задан явно (`ru.tis.TechItemServiceApplicationKt`).

**Роли (с пятого спринта):** полноценное разграничение доступа. Роль определяется при входе и проверяется на бэкенде (`401`/`403`); фронт дополнительно скрывает недоступные действия. Подробности и матрица — в `docs/API.md` и `docs/decisions/008-Sprint-5.md`.

## Frontend

React + Vite (TypeScript), SPA-реестр оборудования (CRUD).

- Компоненты: `EquipmentForm`, `PlanMaintenanceDialog`, `RegisterMaintenanceDialog`, `ConfirmDialog`, `IconButton`, `LoginScreen`, `SummaryView`.
- **Авторизация:** `LoginScreen` (вход по логину/паролю), `api/auth.ts` (`login`/`logout`/`me`). Роль текущего пользователя хранится в состоянии `App`; при `401` на любом запросе приложение возвращает пользователя на экран входа.
- **Ролевое скрытие UI:** добавление/редактирование/удаление — только EMPLOYEE; планирование и регистрация ТО — только TECHNICIAN; история — все роли; раздел «Сводка» — только MANAGER.
- История обслуживания — **встроенный выпадающий список** в строке таблицы (не модальное окно): открывается по иконке «История», закрывается по той же иконке или клику по строке; записи — дочерний список с отступом слева.
- **Сводка (`SummaryView`)** — карточки (всего / в норме / требуется ТО / просрочено) + таблица по типам; автообновление через polling `GET /api/equipment/summary` раз в 5 с. Карточки и ячейки таблицы кликабельны: клик переводит в реестр с нужным фильтром по типу и/или сортировкой по «Статус ТО» (карточка «Всего»/ячейка «Всего» — без сортировки; «В норме» — ASC; «Требуется ТО»/«Просрочено» — DESC).
- Иконки действий в таблице — набор **lucide-react** (`CalendarPlus`, `ClipboardCheck`, `History`, `Pencil`, `Trash2`); у `IconButton` всплывающая подсказка позиционируется через JS (`position: fixed`) с зажимом по границам окна, чтобы текст не выходил за экран, плюс `aria-label`.
- Общение с backend — через `src/api/equipment.ts` (REST по `/api`) и `src/api/auth.ts`; все запросы с `credentials: 'include'` (сессионная cookie).
- Dev-сервер Vite проксирует `/api` на backend (`http://localhost:8080`) — см. `vite.config.ts`.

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