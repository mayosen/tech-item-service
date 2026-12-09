# API — Интерфейс серверной части (REST API)

Интерфейс, который backend предоставляет frontend-у и внешним клиентам. База — `http://localhost:8080`, формат — JSON.

## Ресурс «оборудование»

Базовый путь: `/api/equipment`.

### Эндпоинты

| Метод | Эндпоинт | Описание |
|-------|----------|----------|
| GET | `/api/equipment` | список оборудования (поддерживает `?search=`, `?type=`, `?maintenanceStatus=`, `?sortBy=`, `?sortDir=`) |
| GET | `/api/equipment?search=…` | поиск по названию или инвентарному номеру (без учёта регистра) |
| GET | `/api/equipment?type=LATHE` | фильтр по типу оборудования |
| GET | `/api/equipment?maintenanceStatus=DUE_SOON` | фильтр по статусу ТО (DUE_SOON / OVERDUE); статус вычисляется автоматически |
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

## Коды ответов

| Код | Значение |
|-----|----------|
| `200 OK` | успешный GET / PUT |
| `201 Created` | оборудование создано, запись выполненного ТО создана |
| `204 No Content` | удаление выполнено |
| `400 Bad Request` | невалидные/пустые обязательные поля, пустая дата ТО, пустое описание ТО, планируемая дата ТО в прошлом, дата выполненного ТО в будущем |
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