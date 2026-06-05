# API Documentation

Base URL: `http://localhost:8080`

Authentication: `Authorization: Bearer {jwt_token}`

## Auth

| Method | Endpoint | Description |
|---|---|---|
| POST | /api/auth/register | Register new user |
| POST | /api/auth/login | Login, returns JWT |
| GET | /api/auth/me | Current user profile |

### Register
```json
POST /api/auth/register
{
  "username": "john",
  "email": "john@example.com",
  "password": "secret123",
  "displayName": "John Doe"
}
```

## Users

| Method | Endpoint | Description |
|---|---|---|
| GET | /api/users/me | Get profile |
| PATCH | /api/users/me | Update profile |
| GET | /api/users/search?query= | Search users |

## Contacts

| Method | Endpoint | Description |
|---|---|---|
| GET | /api/contacts | List contacts |
| POST | /api/contacts/request/{userId} | Send contact request |
| POST | /api/contacts/accept/{contactId} | Accept request |
| DELETE | /api/contacts/{contactId} | Remove contact |

## Chats

| Method | Endpoint | Description |
|---|---|---|
| GET | /api/chats | List user chats |
| POST | /api/chats/direct/{userId} | Create/get direct chat |
| POST | /api/chats/group | Create group chat |
| GET | /api/chats/{chatId} | Get chat details |
| DELETE | /api/chats/{chatId} | Delete chat |

### Create Group
```json
POST /api/chats/group
{
  "title": "Project Team",
  "participantIds": ["userId1", "userId2"]
}
```

## Messages

| Method | Endpoint | Description |
|---|---|---|
| GET | /api/chats/{chatId}/messages?page=0&size=50 | Get messages |
| POST | /api/chats/{chatId}/messages | Send message (REST) |
| PATCH | /api/messages/{messageId} | Edit message |
| DELETE | /api/messages/{messageId} | Delete message |
| POST | /api/messages/{messageId}/read | Mark as read |

## WebSocket (STOMP)

Connect: `ws://localhost:8080/ws` (SockJS)

Headers: `Authorization: Bearer {token}`

| Action | Destination |
|---|---|
| Send message | /app/chat/{chatId}/send |
| Subscribe chat | /topic/chat/{chatId} |
| Notifications | /topic/notifications/{chatId} |

### Send payload
```json
{ "chatId": "...", "content": "Hello", "type": "TEXT" }
```

## Search

| Method | Endpoint | Description |
|---|---|---|
| GET | /api/search/mongo?query=&type= | MongoDB search |
| GET | /api/search/elastic?query=&type= | Elasticsearch search |
| GET | /api/search/compare?query=&type= | Compare both |
| POST | /api/search/reindex | Rebuild ES index |

Type values: `MESSAGE`, `CHAT`, `USER`, `ALL`

## Benchmarks

| Method | Endpoint | Description |
|---|---|---|
| GET | /api/benchmarks | List benchmarks |
| GET | /api/benchmarks/summary | Stats with p50/p95 |
| GET | /api/benchmarks/export.csv | Export CSV |
| POST | /api/benchmarks/seed?users=&chats=&messagesPerChat= | Generate test data |

## AI

| Method | Endpoint | Description |
|---|---|---|
| POST | /api/ai/chat | Chat with AI provider |

```json
POST /api/ai/chat
{ "query": "Explain MongoDB vs Elasticsearch" }
```

## Actuator

| Endpoint | Description |
|---|---|
| /actuator/health | Health check |
| /actuator/metrics | Application metrics |
| /actuator/prometheus | Prometheus metrics |
