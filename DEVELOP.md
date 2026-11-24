# DEVELOP.md — Инструкция по разработке

Информационная система учёта и планирования технического обслуживания оборудования.

## Структура проекта

```
tech-item-service/
├── backend/            # Kotlin + Spring Boot (REST API), Gradle
├── frontend/           # React + Vite (TypeScript)
├── docker-compose.yml  # PostgreSQL (и, далее, backend/frontend)
└── docs/
    ├── decisions/      # решения и тех-заметки
    └── Бэклог.md       # техническое задание
```

## Предварительные требования

- JDK 17+ (проект использует toolchain 17).
- Docker (для PostgreSQL).
- Gradle 9.9.3 — не нужен вручную: проект использует wrapper `./gradlew`.

## Backend

### Запуск базы данных (PostgreSQL)

Из корня репозитория:

```bash
docker compose up -d
```

Поднимает `postgres:17` с БД `tech_item_service` (пользователь/пароль `postgres/postgres`). Таблицы создаёт Liquibase автоматически при старте приложения.

### Сборка и тесты

```bash
cd backend
./gradlew test          # компиляция + все тесты
./gradlew build         # сборка (без тестов: ./gradlew build -x test)
```

### Запуск приложения

```bash
cd backend
./gradlew bootRun
```

Или из IntelliJ IDEA: запустить `TechItemServiceApplication`.

Приложение стартует на `http://localhost:8080`. API:

| Метод | Эндпоинт | Описание |
|-------|----------|----------|
| GET | `/api/equipment` | список оборудования (поддерживает `?search=` и `?type=`) |
| GET | `/api/equipment?search=…` | поиск по названию или инвентарному номеру (без учёта регистра) |
| GET | `/api/equipment?type=LATHE` | фильтр по типу оборудования |
| GET | `/api/equipment/{id}` | оборудование по id |
| POST | `/api/equipment` | создать |
| PUT | `/api/equipment/{id}` | обновить |
| PUT | `/api/equipment/{id}/maintenance-date` | назначить/изменить дату следующего ТО (`{"nextMaintenanceDate":"2026-12-20"}`) |
| DELETE | `/api/equipment/{id}` | удалить |

### Конфигурация окружения

По умолчанию backend подключается к `localhost:5433` (docker-compose публикует PostgreSQL на хост-порт **5433**, т.к. порт 5432 на этой машине занят локальным PostgreSQL). При необходимости переопределить переменными окружения:
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.

### Про сборку

Проект собирается стандартными командами `./gradlew ...` и `npm ...`. Репозитории зависимостей уже настроены в `settings.gradle.kts`, `build.gradle.kts`, `gradle-wrapper.properties` и `frontend/.npmrc`. Подробности — в `docs/decisions/002-Tech-Notes.md`.

## Frontend

```bash
cd frontend
npm install          # зависимости (через корпоративный npm-реестр)
npm run dev          # dev-сервер на http://localhost:5173
npm run build        # type-check (tsc) + продакшен-сборка
```

- Реестр оборудования (CRUD) доступен на `http://localhost:5173`.
- Dev-сервер проксирует запросы `/api` на backend (`http://localhost:8080`) — см. `vite.config.ts`.
- Реестр npm настроен в `frontend/.npmrc`.

## Запуск и остановка сервисов (вручную)

Порядок запуска: **PostgreSQL → backend → frontend**. Останавливать — в обратном порядке.

### PostgreSQL (Docker)

```bash
docker compose up -d      # старт
docker compose stop       # остановка (контейнер остаётся)
docker compose down       # остановка и удаление контейнера (данные в volume сохраняются)
```

### Backend (Spring Boot)

```bash
cd backend
./gradlew bootRun         # старт на http://localhost:8080
# остановка: Ctrl+C в терминале, где запущен bootRun
```

### Frontend (Vite)

```bash
cd frontend
npm run dev               # старт на http://localhost:5173
# остановка: Ctrl+C в терминале, где запущен dev
```

После старта всех трёх сервисов реестр доступен на `http://localhost:5173`.

## Docker Compose (весь проект)

> Пункт бэклога разработки (TODO #5): после рефакторинга Docker Compose будет поднимать три образа — frontend, backend, PostgreSQL. Инструкция появится здесь.

## Спринты

Прогресс по спринтам и статусы — в `README.md`.