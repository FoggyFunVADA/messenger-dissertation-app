# Проектирование баз данных

## Принцип polyglot persistence

Каждая СУБД используется для задачи, где она наиболее эффективна.

## MongoDB — операционные данные

| Collection | Назначение |
|---|---|
| users | Профили, credentials (bcrypt hash) |
| contacts | Связи между пользователями (PENDING/ACCEPTED/BLOCKED) |
| chats | DIRECT и GROUP чаты с participantIds |
| messages | История сообщений с text index на content |
| ai_requests | История запросов к AI-провайдеру |

**Почему MongoDB:** гибкая схема для чатов и сообщений, горизонтальное масштабирование, text index для native search.

### Text Index
```javascript
db.messages.createIndex({ content: "text" })
```

## Elasticsearch — поисковый индекс

Index: `messenger_search`

| Поле | Тип | Назначение |
|---|---|---|
| entityType | keyword | MESSAGE, CHAT, USER |
| entityId | keyword | ID исходной сущности |
| title | text | Название чата / displayName |
| content | text | Текст сообщения |
| chatId | keyword | Связь с чатом |
| createdAt | date | Сортировка |

**Почему Elasticsearch:** полнотекстовый поиск, fuzzy matching, highlight, scoring по релевантности.

## PostgreSQL — аналитика экспериментов

### search_benchmarks
```sql
CREATE TABLE search_benchmarks (
    id BIGSERIAL PRIMARY KEY,
    user_id VARCHAR(255),
    query_text VARCHAR(1000),
    search_engine VARCHAR(50),  -- MONGODB | ELASTICSEARCH
    entity_type VARCHAR(50),    -- MESSAGE | CHAT | USER | ALL
    result_count INTEGER,
    duration_ms BIGINT,
    dataset_size BIGINT,
    created_at TIMESTAMP,
    request_id VARCHAR(255),
    success BOOLEAN,
    error_message VARCHAR(2000)
);
```

### search_comparison_runs
```sql
CREATE TABLE search_comparison_runs (
    id BIGSERIAL PRIMARY KEY,
    user_id VARCHAR(255),
    query_text VARCHAR(1000),
    mongo_duration_ms BIGINT,
    elastic_duration_ms BIGINT,
    mongo_result_count INTEGER,
    elastic_result_count INTEGER,
    faster_engine VARCHAR(50),
    created_at TIMESTAMP
);
```

**Почему PostgreSQL:** ACID, SQL-агрегации (AVG, percentile), CSV export, надёжное хранение экспериментальных данных.

## Redis — presence/cache

```
online:{userId} = "1"  TTL 5 min
```

**Почему Redis:** быстрый in-memory доступ для статуса online и будущего кэширования unread counters.

## Синхронизация данных

При seed и CRUD операциях:
1. Запись в MongoDB (source of truth)
2. Индексация в Elasticsearch (search replica)
3. Замеры поиска → PostgreSQL (analytics)

Это обеспечивает корректное сравнение: обе системы ищут по одним и тем же данным.
