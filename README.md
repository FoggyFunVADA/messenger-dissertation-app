# Messenger App

Full-stack веб-мессенджер с несколькими СУБД, поиском сообщений, WebSocket-общением и аналитикой производительности.

## Стек

| Слой | Технологии |
|---|---|
| Backend | Java 17, Spring Boot 3.2, Spring Security, JWT, WebSocket/STOMP |
| Frontend | React 18, TypeScript, Vite, Tailwind CSS, TanStack Query, Recharts |
| БД | MongoDB, Elasticsearch, PostgreSQL, Redis |
| Инфра | Docker Compose, PowerShell/CMD scripts |

---

## Установка инструментов (Windows)

### Автоматически (рекомендуется)

**CMD:**
```cmd
cd C:\Users\user\messenger-app
scripts\setup-tools.cmd
```

**PowerShell:**
```powershell
.\scripts\setup-tools.ps1
```

Скрипт установит через `winget`: **JDK 17**, **Maven**, **Node.js LTS**.

После установки **закройте и откройте** CMD/PowerShell заново, затем проверьте:

```cmd
java -version
mvn -version
node -version
npm -version
```

### Вручную

| Инструмент | Ссылка |
|---|---|
| Java 17 | https://adoptium.net/temurin/releases/?version=17 |
| Maven | https://maven.apache.org/download.cgi |
| Node.js LTS | https://nodejs.org/ |
| Docker Desktop | https://www.docker.com/products/docker-desktop/ |

> **Maven не обязателен глобально** — в проекте есть wrapper: `backend\mvnw.cmd`

---

## Быстрый старт

### 1. Настройка `.env`

**CMD (командная строка):**
```cmd
cd C:\Users\user\messenger-app
scripts\setup-env.cmd
```

**PowerShell:**
```powershell
Copy-Item .env.example .env
```

**Вручную в CMD:**
```cmd
copy .env.example .env
```

### 2. Запуск Docker

```cmd
docker compose up -d
```

Дождитесь healthy-статуса (~1–2 мин для Elasticsearch).

### 3. Запуск Backend

```cmd
cd backend
mvnw.cmd spring-boot:run
```

Если Maven установлен глобально:
```cmd
mvn spring-boot:run
```

Backend: http://localhost:8080

### 4. Запуск Frontend

```cmd
cd ..\frontend
npm install
npm run dev
```

Frontend: http://localhost:5173

### PowerShell (альтернатива)

```powershell
.\scripts\start.ps1 -WithBackend -WithFrontend
```

---

## Сервисы Docker

| Сервис | URL | Credentials |
|---|---|---|
| MongoDB | localhost:27017 | admin / admin123 |
| Mongo Express | http://localhost:8081 | — |
| Elasticsearch | http://localhost:9200 | — |
| Kibana | http://localhost:5601 | — |
| PostgreSQL | localhost:5432 | postgres / postgres123 |
| pgAdmin | http://localhost:5050 | admin@messenger.local / admin123 |
| Redis | localhost:6379 | — |

---

## Структура backend

Каждый модуль разделён по слоям: `controller`, `service`, `model`, `repository`, `dto`.

Подробнее: [docs/backend-structure.md](docs/backend-structure.md)

```
backend/src/main/java/com/messenger/app/
├── auth/          controller, service, security, dto
├── user/          controller, service, model, repository, dto, mapper
├── chat/          ...
├── message/       ...
├── search/        ...
├── benchmark/     ...
├── ai/            controller, service, provider, dto, model
├── websocket/     controller, dto, interceptor
├── config/
└── common/
```

---

## Тесты backend

```cmd
cd backend
mvnw.cmd test
```

| Тип | Примеры |
|---|---|
| Unit | `AuthServiceTest`, `ChatServiceTest`, `MessageServiceTest`, `SearchServiceTest` |
| Controller | `AuthControllerTest` (@WebMvcTest) |
| WebSocket | `ChatWebSocketControllerTest` |
| Integration | `MessengerFlowIntegrationTest`, `WebSocketIntegrationTest` (Testcontainers: MongoDB + PostgreSQL) |

---

## Генерация тестовых данных

```cmd
REM После регистрации пользователя — через UI Benchmark или:
scripts\seed.ps1 -Users 10 -Chats 50 -MessagesPerChat 200
```

---

## Скрипты

| Скрипт | Описание |
|---|---|
| `scripts\setup-env.cmd` | Создать `.env` из `.env.example` (CMD) |
| `scripts\setup-tools.cmd` | Установить JDK, Maven, Node.js |
| `scripts\start.ps1` | Запуск Docker (+ backend/frontend) |
| `scripts\stop.ps1` | Остановка Docker |
| `scripts\rebuild.ps1` | Пересборка |
| `scripts\seed.ps1` | Генерация данных |

---

## Документация

- [architecture.md](docs/architecture.md) — архитектура
- [backend-structure.md](docs/backend-structure.md) — пакеты backend
- [database-design.md](docs/database-design.md) — проектирование БД
- [search-comparison.md](docs/search-comparison.md) — сравнение поиска
- [experiment-plan.md](docs/experiment-plan.md) — план эксперимента
- [api.md](docs/api.md) — REST API

---

## Остановка

```cmd
docker compose down
```

или `scripts\stop.ps1`

---

## Устранение проблем

### BUILD FAILURE без текста ошибки

Причина 1: **Logback** — исправлено в проекте (отсутствовал appender `FILE`).

Причина 2: **PostgreSQL** — `password authentication failed for user "postgres"`.

На Windows часто установлен **локальный PostgreSQL на порту 5432**, а backend подключается к нему вместо Docker.

**Решение:**
```cmd
scripts\check-infra.cmd
docker compose down
docker compose up -d
```

Проект использует PostgreSQL Docker на порту **5433** (см. `.env` → `POSTGRES_PORT=5433`).

### Port 8080 was already in use

```cmd
netstat -ano | findstr :8080
taskkill /PID <номер_процесса> /F
```

Или смените порт в `.env`: `SERVER_PORT=8081`

### Рекомендуемый запуск backend

```cmd
scripts\run-backend.cmd
```

Скрипт проверит Docker, поднимет контейнеры и запустит Spring Boot с загрузкой `.env`.
