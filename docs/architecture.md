# Архитектура приложения

## Обзор

Веб-мессенджер с модулем сравнения поисковых систем MongoDB и Elasticsearch.

```mermaid
flowchart TB
    subgraph Client
        FE[React Frontend<br/>Vite + TypeScript]
    end

    subgraph Backend
        API[Spring Boot REST API]
        WS[WebSocket STOMP<br/>/ws]
        AUTH[JWT Security]
        SEARCH[Search Service]
        BENCH[Benchmark Service]
        AI[AI Provider Abstraction]
    end

    subgraph Databases
        MONGO[(MongoDB<br/>Операционные данные)]
        ES[(Elasticsearch<br/>Поисковый индекс)]
        PG[(PostgreSQL<br/>Аналитика замеров)]
        REDIS[(Redis<br/>Presence/Cache)]
    end

    FE -->|REST /api/*| API
    FE -->|STOMP /ws| WS
    API --> AUTH
    API --> MONGO
    API --> ES
    API --> PG
    API --> REDIS
    WS --> MONGO
    WS --> ES
    SEARCH --> MONGO
    SEARCH --> ES
    SEARCH --> PG
    BENCH --> PG
    BENCH --> MONGO
    BENCH --> ES
    AI --> MONGO
```

## Компоненты

### Frontend (React + Vite)
- SPA с 8 страницами: Login, Register, Messenger, Contacts, Search, Benchmark, AI, Profile
- TanStack Query для кэширования REST-запросов
- Zustand для JWT-сессии
- @stomp/stompjs + sockjs-client для real-time сообщений
- Recharts для визуализации бенчмарков

### Backend (Spring Boot 3.x)
- Модульная архитектура: auth, user, contact, chat, message, websocket, search, benchmark, ai
- JWT-аутентификация через Spring Security
- WebSocket + STOMP для real-time доставки сообщений
- Micrometer + Actuator для метрик

### MongoDB
Основная документоориентированная БД:
- users, contacts, chats, messages, ai_requests

### Elasticsearch
Полнотекстовый поисковый индекс `messenger_search`:
- fuzzy search, highlight, сортировка по релевантности
- Синхронизация при CRUD операциях с сообщениями

### PostgreSQL
Структурированное хранение экспериментальных данных:
- search_benchmarks — каждый поисковый запрос с durationMs
- search_comparison_runs — результаты compare-запросов

### Redis
Опциональный сервис для online presence (TTL 5 минут).

### AI Provider
Абстракция `AIProvider`:
- `MockAIProvider` — по умолчанию, без внешних API
- `OllamaAIProvider` — при `AI_PROVIDER=ollama`

## Поток отправки сообщения

1. Клиент отправляет через WebSocket `/app/chat/{chatId}/send`
2. Backend проверяет JWT и membership в чате
3. Сообщение сохраняется в MongoDB
4. Индексируется в Elasticsearch
5. Broadcast подписчикам `/topic/chat/{chatId}`
6. Уведомление через `/topic/notifications/{chatId}`

## Поток поиска (compare)

1. Клиент вызывает `GET /api/search/compare?query=&type=`
2. Backend выполняет MongoDB search с замером `StopWatch`
3. Backend выполняет Elasticsearch search с замером
4. Результаты сохраняются в PostgreSQL (SearchBenchmark × 2 + SearchComparisonRun)
5. Логирование в `logs/search-benchmark.log`
