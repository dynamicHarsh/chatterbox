# ChatterBox — Build Specification

> Internal spec for agent-driven scaffolding. This is the source of truth.

## Project Structure

```
chatterbox/
├── backend/                    # Spring Boot 3.x + Java 17
│   ├── build.gradle
│   ├── settings.gradle
│   ├── Dockerfile
│   └── src/
│       ├── main/
│       │   ├── java/dev/harsh/chatterbox/
│       │   │   ├── ChatterBoxApplication.java
│       │   │   ├── config/
│       │   │   │   ├── WebSocketConfig.java
│       │   │   │   ├── SecurityConfig.java
│       │   │   │   ├── RedisConfig.java
│       │   │   │   └── CorsConfig.java
│       │   │   ├── auth/
│       │   │   │   ├── AuthController.java
│       │   │   │   ├── AuthService.java
│       │   │   │   ├── JwtProvider.java
│       │   │   │   ├── JwtAuthFilter.java
│       │   │   │   └── dto/
│       │   │   │       ├── LoginRequest.java
│       │   │   │       ├── RegisterRequest.java
│       │   │   │       └── AuthResponse.java
│       │   │   ├── user/
│       │   │   │   ├── User.java
│       │   │   │   ├── UserRepository.java
│       │   │   │   └── UserService.java
│       │   │   ├── room/
│       │   │   │   ├── Room.java
│       │   │   │   ├── RoomMember.java
│       │   │   │   ├── RoomMemberId.java
│       │   │   │   ├── RoomRepository.java
│       │   │   │   ├── RoomMemberRepository.java
│       │   │   │   ├── RoomController.java
│       │   │   │   ├── RoomService.java
│       │   │   │   └── dto/
│       │   │   │       ├── CreateRoomRequest.java
│       │   │   │       └── RoomResponse.java
│       │   │   ├── message/
│       │   │   │   ├── Message.java
│       │   │   │   ├── MessageRepository.java
│       │   │   │   ├── MessageController.java
│       │   │   │   ├── MessageService.java
│       │   │   │   └── dto/
│       │   │   │       ├── SendMessageRequest.java
│       │   │   │       └── MessageResponse.java
│       │   │   ├── chat/
│       │   │   │   ├── ChatWebSocketHandler.java
│       │   │   │   ├── WebSocketSessionManager.java
│       │   │   │   └── RedisMessageSubscriber.java
│       │   │   └── presence/
│       │   │       ├── PresenceService.java
│       │   │       └── PresenceController.java
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── application-dev.yml
│       │       └── db/migration/
│       │           └── V1__init_schema.sql
│       └── test/
│           └── java/dev/harsh/chatterbox/
│               ├── auth/AuthControllerTest.java
│               ├── room/RoomServiceTest.java
│               └── message/MessageServiceTest.java
├── frontend/                   # React + Vite (minimal functional UI)
│   ├── package.json
│   ├── vite.config.js
│   ├── index.html
│   ├── Dockerfile
│   └── src/
│       ├── main.jsx
│       ├── App.jsx
│       ├── api/
│       │   └── client.js          # axios instance with JWT interceptor
│       ├── context/
│       │   └── AuthContext.jsx
│       ├── pages/
│       │   ├── Login.jsx
│       │   ├── Register.jsx
│       │   └── Chat.jsx
│       ├── components/
│       │   ├── RoomList.jsx
│       │   ├── MessageList.jsx
│       │   ├── MessageInput.jsx
│       │   └── OnlineUsers.jsx
│       └── hooks/
│           ├── useWebSocket.js
│           └── useAuth.js
├── docker-compose.yml
├── .gitignore
└── README.md
```

## Tech Stack

### Backend
- **Java 17** + **Spring Boot 3.2.x**
- **Spring WebSocket** (STOMP over WebSocket with SockJS fallback)
- **Spring Security 6** + JWT (io.jsonwebtoken:jjwt 0.12.x)
- **Spring Data JPA** + **PostgreSQL 16**
- **Spring Data Redis** (Lettuce) + **Redis 7**
- **Flyway** for DB migrations
- **Gradle** (Kotlin DSL)
- **Lombok** for boilerplate reduction

### Frontend
- **React 18** + **Vite**
- **SockJS-client** + **@stomp/stompjs** for WebSocket
- **Axios** for REST
- **React Router v6**
- **Minimal CSS** — functional, not pretty. No UI framework.

### Infrastructure
- **Docker Compose**: PostgreSQL 16 + Redis 7
- Backend runs on port 8080, Frontend on port 5173

## API Specification

### Auth
| Method | Endpoint | Body | Response |
|--------|----------|------|----------|
| POST | `/api/auth/register` | `{username, email, password}` | `{token, username}` |
| POST | `/api/auth/login` | `{username, password}` | `{token, username}` |

### Rooms
| Method | Endpoint | Body | Response |
|--------|----------|------|----------|
| POST | `/api/rooms` | `{name, type, memberIds}` | `RoomResponse` |
| GET | `/api/rooms` | — | `List<RoomResponse>` |
| POST | `/api/rooms/{id}/members` | `{userId}` | 200 OK |
| GET | `/api/rooms/{id}` | — | `RoomResponse` |

### Messages
| Method | Endpoint | Params | Response |
|--------|----------|--------|----------|
| GET | `/api/rooms/{id}/messages` | `?cursor=&size=50` | `{messages, nextCursor}` |

### Presence
| Method | Endpoint | Response |
|--------|----------|----------|
| GET | `/api/rooms/{id}/online` | `List<username>` |

### WebSocket (STOMP)
- **Connect**: `ws://localhost:8080/ws` with `Authorization` header
- **Subscribe**: `/topic/room.{roomId}` — receive messages
- **Subscribe**: `/topic/room.{roomId}.presence` — presence updates
- **Send**: `/app/chat.send` with `{roomId, content}` — send message
- **Send**: `/app/chat.typing` with `{roomId}` — typing indicator

## Database Schema

Using Flyway migration `V1__init_schema.sql`:

```sql
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE rooms (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100),
    type VARCHAR(20) NOT NULL CHECK (type IN ('DIRECT', 'GROUP')),
    created_by BIGINT REFERENCES users(id),
    created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE room_members (
    room_id BIGINT REFERENCES rooms(id) ON DELETE CASCADE,
    user_id BIGINT REFERENCES users(id) ON DELETE CASCADE,
    joined_at TIMESTAMP DEFAULT NOW(),
    PRIMARY KEY (room_id, user_id)
);

CREATE TABLE messages (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT REFERENCES rooms(id) ON DELETE CASCADE,
    sender_id BIGINT REFERENCES users(id),
    content TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT NOW()
);
CREATE INDEX idx_messages_room_created ON messages(room_id, created_at DESC);

CREATE TABLE read_receipts (
    user_id BIGINT REFERENCES users(id),
    room_id BIGINT REFERENCES rooms(id),
    last_read_message_id BIGINT REFERENCES messages(id),
    updated_at TIMESTAMP DEFAULT NOW(),
    PRIMARY KEY (user_id, room_id)
);
```

## Build Order (Agent Tasks)

### Phase 1 — Scaffold (Now)
- [x] Project structure, build files, Docker Compose
- [ ] Spring Boot app with all dependencies
- [ ] application.yml with dev profile
- [ ] Flyway migration
- [ ] .gitignore, README

### Phase 2 — Auth
- [ ] User entity + repository
- [ ] JwtProvider (generate, validate, extract)
- [ ] JwtAuthFilter (OncePerRequestFilter)
- [ ] SecurityConfig (filter chain, permit /api/auth/**)
- [ ] AuthController + AuthService (register, login)

### Phase 3 — Rooms
- [ ] Room, RoomMember entities + repositories
- [ ] RoomService (create, list, addMember)
- [ ] RoomController

### Phase 4 — WebSocket Chat
- [ ] WebSocketConfig (STOMP endpoints, interceptors)
- [ ] ChatWebSocketHandler (message send, JWT validation on connect)
- [ ] WebSocketSessionManager (track active sessions per room)
- [ ] MessageService (save + broadcast)
- [ ] Redis Pub/Sub for cross-instance routing

### Phase 5 — Presence
- [ ] PresenceService (Redis SET with TTL, heartbeat)
- [ ] Presence events on WebSocket connect/disconnect
- [ ] PresenceController

### Phase 6 — Message History
- [ ] Cursor-based pagination in MessageRepository
- [ ] MessageController (GET with cursor)

### Phase 7 — Frontend
- [ ] React + Vite scaffold
- [ ] Auth pages (Login, Register)
- [ ] Chat page (room list + message area + input)
- [ ] WebSocket hook (connect, subscribe, send)
- [ ] Online users sidebar

### Phase 8 — Polish
- [ ] Docker Compose with all services
- [ ] README with architecture diagram + setup instructions
- [ ] Screen recording / GIF for README

## Key Implementation Notes

1. **STOMP over raw WebSocket**: STOMP gives us topic-based routing (`/topic/room.{id}`) for free. SockJS provides fallback for environments where WebSocket is blocked.

2. **Redis Pub/Sub pattern**: On message send → publish to Redis channel `chat:room:{roomId}`. All app instances subscribe. The subscriber broadcasts to local WebSocket sessions only.

3. **JWT in WebSocket**: Pass JWT as query param during STOMP connect (`/ws?token=xxx`). Validate in `ChannelInterceptor` on CONNECT frame.

4. **Cursor pagination**: Use `created_at` as cursor. Query: `WHERE room_id = ? AND created_at < ? ORDER BY created_at DESC LIMIT ?`. Return last message's `created_at` as `nextCursor`.

5. **Presence TTL**: Set Redis key `presence:user:{userId}` with 60s TTL. Client sends heartbeat every 30s via STOMP. On disconnect, delete key immediately.
