# ChatterBox

Real-time chat application with rooms, presence tracking, and WebSocket messaging.

## Architecture

```
┌──────────┐       WebSocket / REST       ┌──────────────┐
│  React   │ ◄──────────────────────────► │  Spring Boot │
│  (Vite)  │        :8080                 │   Backend    │
│  :3000   │                              └──────┬───────┘
└──────────┘                                     │
                                          ┌──────┴───────┐
                                          │              │
                                    ┌─────▼─────┐ ┌─────▼─────┐
                                    │ PostgreSQL │ │   Redis   │
                                    │   :5432    │ │   :6379   │
                                    └───────────┘ └───────────┘
```

## Tech Stack

**Backend:** Java 17, Spring Boot 3.2, Spring Security + JWT, Spring WebSocket (STOMP), Spring Data JPA, Flyway, PostgreSQL 16, Redis 7

**Frontend:** React 18, Vite, SockJS + STOMP, Axios, React Router v6

**Infra:** Docker Compose, Gradle (Kotlin DSL)

## Quick Start

### Docker (recommended)

```bash
docker-compose up
```

Frontend at `http://localhost:3000`, Backend at `http://localhost:8080`.

### Manual

1. Start Postgres and Redis (or use `docker-compose up postgres redis`)
2. Run backend:
   ```bash
   cd backend && ./gradlew bootRun
   ```
3. Run frontend:
   ```bash
   cd frontend && npm install && npm run dev
   ```

## API Overview

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/register` | Register new user |
| POST | `/api/auth/login` | Login |
| POST | `/api/rooms` | Create room |
| GET | `/api/rooms` | List user's rooms |
| GET | `/api/rooms/{id}` | Get room details |
| POST | `/api/rooms/{id}/members` | Add member to room |
| GET | `/api/rooms/{id}/messages` | Get messages (cursor pagination) |
| GET | `/api/rooms/{id}/online` | Get online users |
| WS | `/ws` | STOMP WebSocket endpoint |

---

Built by Harsh Sonkar
