# Сравнение поисковых систем

## Режимы поиска

### 1. MongoDB Native Search
- **Text index** на поле `messages.content`
- Fallback: regex case-insensitive поиск
- Поиск пользователей: `$regex` по username/displayName
- Поиск чатов: `findByTitleContainingIgnoreCase`

### 2. Elasticsearch Full-Text Search
- Index `messenger_search` с multi_match query
- **Fuzzy search** (`fuzziness: AUTO`)
- **Highlight** результатов
- Filter по entityType
- Scoring по релевантности BM25

### 3. Compare Mode
Один запрос выполняет оба поиска последовательно и возвращает:
```json
{
  "query": "мессенджер",
  "mongo": { "durationMs": 40, "resultCount": 10, "results": [] },
  "elasticsearch": { "durationMs": 8, "resultCount": 12, "results": [] },
  "fasterEngine": "ELASTICSEARCH"
}
```

## Собираемые метрики

| Метрика | Описание |
|---|---|
| durationMs | Время выполнения запроса (StopWatch) |
| resultCount | Количество найденных документов |
| datasetSize | Общее число сообщений в MongoDB |
| searchEngine | MONGODB или ELASTICSEARCH |
| entityType | MESSAGE, CHAT, USER, ALL |
| success | Успешность запроса |
| fasterEngine | Победитель в compare mode |

## Логирование

- **Файл:** `logs/search-benchmark.log`
- **БД:** PostgreSQL таблицы search_benchmarks, search_comparison_runs
- **Формат лога:** `BENCHMARK engine=MONGODB query='...' durationMs=40 results=10`

## Как запустить тест

1. Запустите Docker Compose
2. Запустите backend и frontend
3. Зарегистрируйтесь и войдите
4. На странице **Benchmark** сгенерируйте dataset (Small/Medium/Large)
5. На странице **Search** выберите режим Compare и выполните запросы
6. На странице **Benchmark** просмотрите графики и экспортируйте CSV

## Интерпретация результатов

- **Elasticsearch** обычно быстрее на больших объёмах благодаря inverted index
- **MongoDB** может быть сопоставим на малых dataset (< 1000 сообщений)
- **p95** показывает worst-case latency (важно для UX)
- Различие в resultCount может указывать на различия в tokenization/fuzzy matching

## API Endpoints

```
GET /api/search/mongo?query=&type=
GET /api/search/elastic?query=&type=
GET /api/search/compare?query=&type=
POST /api/search/reindex
GET /api/benchmarks/summary
GET /api/benchmarks/export.csv
POST /api/benchmarks/seed?users=&chats=&messagesPerChat=
```
