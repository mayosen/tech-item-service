# DEVELOP.md — Инструкция по разработке

Информационная система учёта и планирования технического обслуживания оборудования.

Документация проекта разнесена по файлам:

- `docs/ARCH.md` — **архитектура** проекта (стек, слои, модель, поток данных).
- `docs/API.md` — **интерфейс серверной части** (REST API, форматы, коды ответов).
- `docs/decisions/` — решения и тех-заметки.

Здесь — только то, что нужно для локальной разработки: сборка, тесты, запуск.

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

Приложение стартует на `http://localhost:8080`. Описание эндпоинтов и форматов — в `docs/API.md`.

Вход в приложение — по логину/паролю (Spring Security). Предсозданные учётки: `employee/employee`, `technician/technician`, `manager/manager` (роли см. в `README.md`). В `docs/API.md` описан полный процесс входа/выхода и матрица доступа.

### Генерация хэша пароля (ручное добавление пользователя)

В проекте есть вспомогательный скрипт `ru.tis.tools.PasswordHashGenerator` (функция `main`), который запускается отдельно от приложения через Gradle-задачу:

```bash
cd backend
./gradlew generatePasswordHash --args="<пароль>"   # печатает BCrypt-хэш
```

Применение: сгенерировать хэш и вставить нового пользователя вручную в таблицу `app_user`:

```sql
INSERT INTO app_user (username, password_hash, role) VALUES ('ivanov', '<hash>', 'EMPLOYEE');
```

Роль — одно из `EMPLOYEE` / `TECHNICIAN` / `MANAGER`. Таблица `app_user` универсальна, число пользователей не ограничено.

### Конфигурация окружения

По умолчанию backend подключается к `localhost:5433` (docker-compose публикует PostgreSQL на хост-порт **5433**). При необходимости переопределить переменными окружения:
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