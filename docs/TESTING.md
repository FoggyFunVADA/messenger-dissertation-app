# Тестирование backend

## Запуск

```cmd
cd backend
mvnw.cmd test
```

**Требования:** JDK 17+, Docker (для интеграционных тестов с Testcontainers: MongoDB, PostgreSQL).

## Покрытие кода (JaCoCo)

После `mvnw.cmd test` отчёт генерируется автоматически:

| Файл | Описание |
|------|----------|
| `backend/target/site/jacoco/index.html` | HTML-отчёт по пакетам и классам |
| `backend/target/jacoco.exec` | Сырые данные (для CI) |

Повторно только отчёт без тестов:

```cmd
mvnw.cmd jacoco:report
```

Пороги в `pom.xml` намеренно не заданы — сначала смотрим фактическое покрытие и дополняем тесты по критичным модулям.

## Уровни тестов

| Уровень | Где | Зависимости |
|---------|-----|-------------|
| **Unit** | `**/service/*Test`, `**/support/*Test` | Mockito, без Spring контекста |
| **Web slice** | `**/controller/*Test` | `@WebMvcTest`, Security mock |
| **Integration** | `integration/*Test` | Spring Boot + Testcontainers |

### Инфраструктура (`com.messenger.app.support`)

| Класс | Назначение |
|-------|------------|
| `AbstractIntegrationTest` | MongoDB + PostgreSQL в Docker; ES/Redis отключены; `MessageIndexService` — mock |
| `IntegrationTestSupport` | Регистрация пользователя, логин admin, JWT-заголовки |

## Каталог тестов

### Интеграционные (`integration/`)

| Тест | Что проверяет |
|------|----------------|
| `MessengerFlowIntegrationTest` | Регистрация → запрос контакта → accept → direct chat → send/read message |
| `MessageEditForwardIntegrationTest` | PATCH редактирование; POST forward в другой чат |
| `BenchmarkSeedCleanupIntegrationTest` | Admin seed → пользователи в Mongo → DELETE seed → очистка |
| `AdminUsersMappingIntegrationTest` | `GET /api/users/admin` зарегистрирован (не 500 static resource) |
| `WebSocketIntegrationTest` | JWT для WebSocket-аутентификации в контексте приложения |

### Auth

| Тест | Что проверяет |
|------|----------------|
| `AuthControllerTest` | REST: register, валидация email |
| `AuthServiceTest` | Регистрация, логин, создание admin |
| `JwtServiceTest` | Генерация и валидация JWT |

### Сообщения и чаты

| Тест | Что проверяет |
|------|----------------|
| `MessageServiceTest` | Отправка, редактирование, пересылка, удаление, read |
| `ChatServiceTest` | Создание чатов, удаление группы (права) |
| `ChatWebSocketControllerTest` | STOMP mapping сообщений |

### Контакты, файлы, поиск

| Тест | Что проверяет |
|------|----------------|
| `ContactServiceTest` | Запрос и принятие контакта |
| `FileStorageServiceTest` | Валидация загрузки |
| `ContentDispositionInlineTest` | Безопасный `Content-Disposition` для Tomcat |
| `SearchServiceTest` | Mongo/Elastic search + логирование бенчмарков |
| `SearchScopeServiceTest` | Фильтр benchmark vs user chat scope |

### Benchmark и админка

| Тест | Что проверяет |
|------|----------------|
| `BenchmarkSeedServiceTest` | Seed prefix; clear + ES delete; пропуск mixed chats |
| `BenchmarkLoggingServiceTest` | Запись замеров в PostgreSQL |
| `UserControllerAdminTest` | `GET /api/users/admin` для роли ADMIN |

### Прочее

| Тест | Что проверяет |
|------|----------------|
| `NotificationServiceTest` | Создание и удаление уведомлений |
| `MockAIProviderTest` | Mock AI provider |

## Профиль `test`

`src/test/resources/application-test.yml`:

- отключены Elasticsearch и Redis autoconfig;
- admin: `admin` / `admin123` (для интеграционных seed-тестов);
- JWT test secret.

## CI / локальная отладка

Один тест:

```cmd
mvnw.cmd test -Dtest=BenchmarkSeedCleanupIntegrationTest
```

Интеграционные тесты без Docker упадут на старте контейнеров — убедитесь, что Docker Desktop запущен.
