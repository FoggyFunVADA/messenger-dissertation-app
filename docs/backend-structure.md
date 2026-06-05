# Структура backend-пакетов

Каждый доменный модуль организован по слоям (layered architecture):

```
com.messenger.app/
├── MessengerApplication.java
├── auth/
│   ├── controller/     REST: регистрация, логин
│   ├── service/          AuthService, JwtService, CustomUserDetailsService
│   ├── security/         JwtAuthenticationFilter
│   └── dto/              RegisterRequest, LoginRequest, AuthResponse
├── user/
│   ├── controller/
│   ├── service/
│   ├── model/            MongoDB @Document User
│   ├── repository/
│   ├── dto/
│   └── mapper/
├── contact/
│   ├── controller|service|model|repository|dto/
├── chat/
│   ├── controller|service|model|repository|dto/
├── message/
│   ├── controller|service|model|repository|dto/
├── search/
│   ├── controller|service|model|repository|dto/
├── benchmark/
│   ├── controller|service|model|repository|dto/
├── ai/
│   ├── controller|service|model|repository|dto/
│   └── provider/         AIProvider, MockAIProvider, OllamaAIProvider
├── websocket/
│   ├── controller/       ChatWebSocketController
│   ├── dto/              ChatMessagePayload
│   └── interceptor/      WebSocketAuthInterceptor
├── config/               Spring configuration
└── common/
    ├── enums/
    └── exception/
```

## Соглашения

| Слой | Ответственность |
|------|-----------------|
| `controller` | HTTP/WebSocket endpoints, валидация входа |
| `service` | Бизнес-логика |
| `model` | MongoDB documents / JPA entities |
| `repository` | Spring Data repositories |
| `dto` | Request/Response объекты API |
| `mapper` | Преобразование model ↔ dto |

## Тесты

Полный каталог, JaCoCo и Testcontainers: **[TESTING.md](TESTING.md)**.

```cmd
cd backend
mvnw.cmd test
```

Отчёт покрытия: `backend/target/site/jacoco/index.html`
