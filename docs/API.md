# API — Интерфейс серверной части (REST API)

Интерфейс, который backend предоставляет frontend-у и внешним клиентам. База — `http://localhost:8080`, формат — JSON.

## Ресурс «оборудование»

Базовый путь: `/api/equipment`.

### Эндпоинты

| Метод | Эндпоинт | Описание |
|-------|----------|----------|
| GET | `/api/equipment` | список оборудования (поддерживает `?search=`, `?type=`, `?maintenanceStatus=`) |
| GET | `/api/equipment?search=…` | поиск по названию или инвентарному номеру (без учёта регистра) |
| GET | `/api/equipment?type=LATHE` | фильтр по типу оборудования |
| GET | `/api/equipment?maintenanceStatus=DUE_SOON` | фильтр по статусу ТО (DUE_SOON / OVERDUE); статус вычисляется автоматически |
| GET | `/api/equipment/{id}` | оборудование по id |
| POST | `/api/equipment` | создать |
| PUT | `/api/equipment/{id}` | обновить |
| PUT | `/api/equipment/{id}/maintenance-date` | назначить/изменить дату следующего ТО |
| DELETE | `/api/equipment/{id}` | удалить |

Параметры `search`, `type`, `maintenanceStatus` опциональны и **комбинируются** между собой.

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

## Коды ответов

| Код | Значение |
|-----|----------|
| `200 OK` | успешный GET / PUT |
| `201 Created` | оборудование создано |
| `204 No Content` | удаление выполнено |
| `400 Bad Request` | невалидные/пустые обязательные поля, пустая дата ТО |
| `404 Not Found` | обращение к несуществующему `id` |

## Пример ответа (элемент списка)

```json
{
  "id": 1,
  "name": "16К20",
  "type": "LATHE",
  "inventoryNumber": "001",
  "nextMaintenanceDate": "2026-12-04",
  "maintenanceStatus": "DUE_SOON"
}
```

## Связанные документы

- `docs/ARCH.md` — архитектура проекта (слои backend, модель).
- `DEVELOP.md` — сборка и запуск.