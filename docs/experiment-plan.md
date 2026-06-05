# План эксперимента

## Цель

Сравнить производительность полнотекстового поиска MongoDB (native text index) и Elasticsearch на идентичных данных мессенджера.

## Гипотезы

1. Elasticsearch обеспечивает более быстрый поиск при dataset > 10 000 сообщений
2. MongoDB text search достаточен для малых объёмов (< 1 000 сообщений)
3. Elasticsearch даёт более релевантные результаты благодаря fuzzy search и scoring

## Подготовка

### Оборудование
- Windows 10/11, Docker Desktop
- RAM: минимум 8 GB (рекомендуется 16 GB для Large dataset)
- Java 17+, Node.js 18+, Maven 3.8+

### Dataset

| Уровень | Users | Chats | Messages/Chat | Total Messages |
|---|---|---|---|---|
| Small | 10 | 50 | 20 | 1 000 |
| Medium | 10 | 50 | 200 | 10 000 |
| Large | 20 | 100 | 1 000 | 100 000 |

Генерация через `POST /api/benchmarks/seed` или UI BenchmarkPage.

## Методика

### 1. Подготовка данных
```powershell
docker compose up -d
cd backend; mvn spring-boot:run
# Зарегистрироваться, затем:
.\scripts\seed.ps1 -Users 10 -Chats 50 -MessagesPerChat 200
```

### 2. Поисковые запросы (одинаковые для обеих систем)
- `мессенджер`
- `приложение`
- `mongodb`
- `elasticsearch`
- `поиск`
- `spring`
- `сообщение`
- `benchmark`
- `анализ`
- `данные`

### 3. Выполнение
Для каждого запроса и каждого размера dataset:
1. `GET /api/search/mongo?query=X&type=MESSAGE`
2. `GET /api/search/elastic?query=X&type=MESSAGE`
3. `GET /api/search/compare?query=X&type=ALL`

Повторить 10 раз для статистической значимости.

### 4. Сбор метрик
- durationMs из API response
- AVG, p50, p95 из `/api/benchmarks/summary`
- Экспорт CSV: `/api/benchmarks/export.csv`

## Анализ

### Таблица результатов (пример)

| Dataset | Engine | Avg (ms) | p50 (ms) | p95 (ms) | Avg Results |
|---|---|---|---|---|---|
| 1K | MongoDB | 15 | 12 | 30 | 8 |
| 1K | Elasticsearch | 10 | 8 | 20 | 10 |
| 10K | MongoDB | 85 | 70 | 150 | 12 |
| 10K | Elasticsearch | 12 | 10 | 25 | 15 |
| 100K | MongoDB | 450 | 380 | 800 | 15 |
| 100K | Elasticsearch | 18 | 15 | 35 | 18 |

### Критерии оценки
1. **Latency:** durationMs (primary metric)
2. **Throughput:** queries per second (optional load test)
3. **Relevance:** resultCount и manual review highlights
4. **Scalability:** degradation ratio при увеличении dataset

## Ожидаемые выводы

1. MongoDB подходит как единственная БД для MVP-мессенджера с базовым поиском
2. Elasticsearch необходим для production-grade full-text search
3. Polyglot persistence оправдан: MongoDB для операций, ES для поиска, PostgreSQL для аналитики
4. Overhead синхронизации ES оправдан выигрышем в скорости поиска

## Воспроизводимость

Все параметры фиксируются:
- Версии Docker images (mongo:7.0, ES 8.12.2, postgres:16)
- Seed parameters (users, chats, messagesPerChat)
- Query list (фиксированный набор)
- Hardware specs
