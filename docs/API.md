# API — Интерфейс серверной части (REST API)

Интерфейс, который backend предоставляет frontend-у и внешним клиентам. База — `http://localhost:8080`, формат — JSON.

> **Авторизация:** все эндпоинты `/api/**` (кроме `/api/login`) требуют аутентифицированной сессии (cookie `JSESSIONID`). Без сессии → `401`; с сессией, но без права → `403`. Подробнее — раздел «Авторизация».

## Авторизация

Авторизация — Spring Security, серверная сессия (form-login), пароли хранятся как BCrypt-хэши. Вход и выход выполняются на фронте через `fetch` с `credentials: 'include'`.

| Метод | Эндпоинт | Тело | Описание |
|-------|----------|------|----------|
| POST | `/api/login` | `username`, `password` (form-urlencoded) | вход; `200` при успехе, `401` при неверных данных |
| POST | `/api/logout` | — | завершение сессии; `200` |
| GET | `/api/auth/me` | — | текущий пользователь: `{ "username": "manager", "role": "MANAGER" }` |

Предсозданные учётные записи (по одной на роль, пароль в открытом виде только для демо):

| Логин | Пароль | Роль |
|-------|--------|------|
| `employee` | `employee` | Сотрудник (EMPLOYEE) |
| `technician` | `technician` | Технический специалист (TECHNICIAN) |
| `manager` | `manager` | Руководитель подразделения (MANAGER) |

Таблица `app_user` универсальна — число пользователей не ограничено. Дополнительных пользователей можно добавлять вручную: сгенерировать BCrypt-хэш пароля (`./gradlew generatePasswordHash --args="<пароль>"`, см. DEVELOP.md) и вставить запись `INSERT INTO app_user (username, password_hash, role) VALUES (...)`.

### Разграничение доступа (матрица ролей)

| Действие | EMPLOYEE | TECHNICIAN | MANAGER |
|----------|:---:|:---:|:---:|
| Добавление / редактирование / удаление оборудования | ✅ | — | — |
| Планирование ТО (`maintenance-date`) | — | ✅ | — |
| Регистрация выполненного ТО (`maintenance-records`) | — | ✅ | — |
| Просмотр реестра и истории ТО | ✅ | ✅ | ✅ |
| Общая сводка (`/api/equipment/summary`) | — | — | ✅ |

## Ресурс «оборудование»

Базовый путь: `/api/equipment`.

### Эндпоинты

| Метод | Эндпоинт | Описание |
|-------|----------|----------|
| GET | `/api/equipment` | список оборудования (поддерживает `?search=`, `?type=`, `?maintenanceStatus=`, `?sortBy=`, `?sortDir=`) |
| GET | `/api/equipment?search=…` | поиск по названию или инвентарному номеру (без учёта регистра) |
| GET | `/api/equipment?type=LATHE` | фильтр по типу оборудования |
| GET | `/api/equipment?maintenanceStatus=DUE_SOON` | фильтр по статусу ТО (DUE_SOON / OVERDUE); статус вычисляется автоматически |
| GET | `/api/equipment/summary` | общая сводка о состоянии ТО (см. раздел «Сводка»); доступ — MANAGER |
| GET | `/api/equipment/{id}` | оборудование по id |
| POST | `/api/equipment` | создать |
| PUT | `/api/equipment/{id}` | обновить |
| PUT | `/api/equipment/{id}/maintenance-date` | назначить/изменить дату следующего ТО |
| POST | `/api/equipment/{id}/maintenance-records` | зарегистрировать выполненное ТО |
| GET | `/api/equipment/{id}/maintenance-records` | история обслуживания (от новых к старым) |
| DELETE | `/api/equipment/{id}` | удалить |

Параметры `search`, `type`, `maintenanceStatus`, `sortBy`, `sortDir` опциональны. Фильтры (`search`, `type`, `maintenanceStatus`) **комбинируются** между собой; сортировка применяется к уже отфильтрованному списку.

### Сортировка

Сортировка задаётся парой параметров `sortBy` + `sortDir`, действует **по одному столбцу за раз**:

- `sortBy` — одно из: `NAME`, `TYPE`, `INVENTORY_NUMBER`, `NEXT_MAINTENANCE_DATE`, `MAINTENANCE_STATUS`. Неизвестное значение → `400`.
- `sortDir` — `ASC` / `DESC` (если не указан при заданном `sortBy` — трактуется как `ASC`).

| `sortBy` | Логика |
|----------|--------|
| `NAME` | по названию, без учёта регистра |
| `TYPE` | по коду типа (`LATHE` < `MILLING` < `DRILLING` < `GRINDING`) |
| `INVENTORY_NUMBER` | по инвентарному номеру, без учёта регистра |
| `NEXT_MAINTENANCE_DATE` | по дате следующего ТО; записи **без даты — в конце** (для ASC) |
| `MAINTENANCE_STATUS` | по статусу ТО (`OK` < `DUE_SOON` < `OVERDUE`) |

Примеры:

```
GET /api/equipment?sortBy=NAME&sortDir=ASC
GET /api/equipment?sortBy=NEXT_MAINTENANCE_DATE&sortDir=DESC
GET /api/equipment?sortBy=MAINTENANCE_STATUS&sortDir=DESC&maintenanceStatus=OVERDUE
```

Если `sortBy` не задан — список сортируется по возрастанию `id`.

### Статусы ТО

`maintenanceStatus` вычисляется на лету по дате `nextMaintenanceDate` относительно текущей даты и возвращается в каждом элементе списка:

| Статус | Условие |
|--------|---------|
| `OVERDUE` | дата ТО уже прошла |
| `DUE_SOON` | до ТО осталось 7 дней или меньше |
| `OK` | до ТО больше 7 дней или дата не назначена |

## Форматы запросов

### Создание / обновление оборудования

`POST /api/equipment` и `PUT /api/equipment/{id}` принимают тело:

```json
{
  "name": "16К20",
  "type": "LATHE",
  "inventoryNumber": "001"
}
```

- `name` — обязательное (не пустое).
- `type` — обязательное, одно из `LATHE` / `MILLING` / `DRILLING` / `GRINDING`.
- `inventoryNumber` — обязательное (не пустое).

### Назначение даты следующего ТО

`PUT /api/equipment/{id}/maintenance-date` принимает тело:

```json
{
  "nextMaintenanceDate": "2026-12-20"
}
```

**Ограничение даты:** планируемое ТО не может быть в прошлом — минимальное допустимое значение — текущая дата. Дата в прошлом → `400 Bad Request`.

### Регистрация выполненного ТО

`POST /api/equipment/{id}/maintenance-records` принимает тело:

```json
{
  "maintenanceDate": "2026-12-01",
  "description": "Замена масла в редукторе"
}
```

- `maintenanceDate` — обязательное, дата проведения ТО (формат `YYYY-MM-DD`).
- `description` — обязательное (не пустое), описание выполненных работ.

**Ограничение даты:** дата проведения ТО не может быть в будущем — максимальное допустимое значение — текущая дата. Дата в будущем → `400 Bad Request`.

**Побочный эффект:** если у оборудования дата следующего ТО (`nextMaintenanceDate`) наступила или просрочена (≤ текущей даты), после регистрации выполненного ТО она **сбрасывается в `null`** (обслуживание считается выполненным, статус ТО становится `OK`). Если дата в будущем — остаётся без изменений.

Ответ — созданная запись `MaintenanceRecord`:

```json
{
  "id": 3,
  "equipmentId": 1,
  "maintenanceDate": "2026-12-01",
  "description": "Замена масла в редукторе"
}
```

### История обслуживания

`GET /api/equipment/{id}/maintenance-records` возвращает массив `MaintenanceRecord` для оборудования, **отсортированный от новых к старым** по `maintenanceDate`. Если записей нет — пустой массив.

```json
[
  {
    "id": 3,
    "equipmentId": 1,
    "maintenanceDate": "2026-12-01",
    "description": "Замена масла в редукторе"
  },
  {
    "id": 1,
    "equipmentId": 1,
    "maintenanceDate": "2026-11-05",
    "description": "Ревизия станка"
  }
]
```

Поле `hasMaintenanceRecords` в элементе списка (`GET /api/equipment`) показывает, есть ли у оборудования хотя бы одна запись в истории, и используется фронтендом, чтобы скрыть/деактивировать кнопку «История» при отсутствии записей.

## Сводка о состоянии ТО

`GET /api/equipment/summary` (доступ — только MANAGER) возвращает агрегированные показатели по всему реестру:

```json
{
  "total": 20,
  "ok": 12,
  "dueSoon": 5,
  "overdue": 3,
  "byType": [
    { "type": "LATHE", "total": 9, "ok": 5, "dueSoon": 3, "overdue": 1 }
  ]
}
```

- `total` — всего станков; `ok` / `dueSoon` / `overdue` — количество по статусам ТО (см. «Статусы ТО»).
- `byType` — разбивка по типам оборудования (`LATHE` / `MILLING` / `DRILLING` / `GRINDING`), все четыре типа присутствуют всегда (с нулевыми значениями, если станков нет).

Значения вычисляются на лету и автоматически отражают текущее состояние данных.

## Коды ответов

| Код | Значение |
|-----|----------|
| `200 OK` | успешный GET / PUT |
| `201 Created` | оборудование создано, запись выполненного ТО создана |
| `204 No Content` | удаление выполнено |
| `400 Bad Request` | невалидные/пустые обязательные поля, пустая дата ТО, пустое описание ТО, планируемая дата ТО в прошлом, дата выполненного ТО в будущем |
| `401 Unauthorized` | запрос без аутентифицированной сессии, неверный логин/пароль при входе |
| `403 Forbidden` | сессия есть, но роль не имеет доступа к операции |
| `404 Not Found` | обращение к несуществующему `id` |

## Пример ответа (элемент списка)

```json
{
  "id": 1,
  "name": "16К20",
  "type": "LATHE",
  "inventoryNumber": "001",
  "nextMaintenanceDate": "2026-12-04",
  "maintenanceStatus": "DUE_SOON",
  "hasMaintenanceRecords": true
}
```

## Связанные документы

- `docs/ARCH.md` — архитектура проекта (слои backend, модель).
- `DEVELOP.md` — сборка и запуск.