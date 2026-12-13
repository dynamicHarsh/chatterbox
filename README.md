# ChatterBox

Real-time group chat application with rooms, presence tracking, read receipts, and full-text message search — built with Spring Boot and React.

## Features

- **Real-time messaging** via STOMP over WebSocket (SockJS fallback)
- **Room-based chat** — create, discover, and join group rooms
- **Online presence** — Redis TTL-based tracking with live updates
- **Read receipts** — sent (&#10003;) and read (&#10003;&#10003;) indicators per message
- **Full-text search** — PostgreSQL `tsvector` with GIN index and relevance ranking
- **Jump to message** — click a search result to scroll and highlight the original message
- **JWT authentication** — stateless auth with token-based WebSocket handshake
- **Cursor pagination** — efficient message loading with timestamp-based cursors
- **Redis Pub/Sub** — cross-instance message broadcasting for horizontal scaling
- **Dark theme UI**

## Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         Client (React)                          │
│  Auth Context ─── Axios + JWT ──── SockJS + STOMP Client        │
└──────┬──────────────────────────────────────┬───────────────────┘
       │ REST (HTTP)                          │ WebSocket (STOMP)
       ▼                                      ▼
┌──────────────────────────────────────────────────────────────────┐
│                     Spring Boot Backend                          │
│                                                                  │
│  ┌─────────────┐  ┌─────────────┐  ┌──────────────────────────┐ │
│  │ Auth        │  │ Room        │  │ Chat (STOMP Controller)  │ │
│  │ Controller  │  │ Controller  │  │ + Membership enforcement │ │
│  │ + JWT Filter│  │ + Service   │  │ + Redis Pub/Sub          │ │
│  └──────┬──────┘  └──────┬──────┘  └──────────┬───────────────┘ │
│         │                │                     │                 │
│  ┌──────┴──────┐  ┌──────┴──────┐  ┌──────────┴───────────────┐ │
│  │ Message     │  │ Presence    │  │ Read Receipt             │ │
│  │ Controller  │  │ Service     │  │ Service + WS broadcast   │ │
│  │ + Search    │  │ (Redis TTL) │  │                          │ │
│  └─────────────┘  └─────────────┘  └──────────────────────────┘ │
│                                                                  │
│  Security Config ── WebSocket Config ── Global Exception Handler │
└──────────┬──────────────────────────────────┬────────────────────┘
           │                                  │
     ┌─────▼──────┐                    ┌──────▼──────┐
     │ PostgreSQL  │                    │    Redis    │
     │   :5432     │                    │    :6379    │
     │             │                    │             │
     │ users       │                    │ Pub/Sub     │
     │ rooms       │                    │  channels   │
     │ messages    │                    │ Presence    │
     │  + tsvector │                    │  TTL keys   │
     │ read_receipts│                   │             │
     └─────────────┘                    └─────────────┘
```

### Request Flows

**Send a message (WebSocket):**
1. Client sends STOMP frame to `/app/chat.send` with `{roomId, content}`
2. `ChatController` validates JWT, checks room membership
3. `MessageService` persists to PostgreSQL, publishes to Redis channel `chat:room:{roomId}`
4. `RedisMessageSubscriber` picks up the event, broadcasts to all STOMP subscribers on `/topic/room.{roomId}`

**Full-text search:**
1. Client hits `GET /api/rooms/{id}/messages/search?q=keyword`
2. PostgreSQL matches against `search_vector` column using `plainto_tsquery`
3. Results ranked by `ts_rank`, returned with sender info
4. Click result → fetches message context via `/messages/context`, scrolls and highlights

**Presence tracking:**
1. On WebSocket CONNECT → Redis key `presence:user:{userId}` set with 60s TTL
2. Client heartbeats every 30s refresh the TTL
3. On DISCONNECT → key deleted immediately
4. Presence changes broadcast to `/topic/room.{roomId}.presence`

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Backend | Java 17, Spring Boot 3.2, Spring Security 6, Spring WebSocket |
| Auth | JWT (jjwt 0.12.6), stateless |
| Database | PostgreSQL 16, Flyway migrations, Spring Data JPA |
| Cache/Pubsub | Redis 7 (Lettuce), Pub/Sub + TTL presence |
| Search | PostgreSQL tsvector + GIN index |
| Frontend | React 18, Vite, SockJS + STOMP.js, Axios |
| Build | Maven, Docker Compose |

## Database Schema

5 tables with indexes:

```sql
users          (id, username, email, password_hash, created_at)
rooms          (id, name, type[DIRECT|GROUP], created_by, created_at)
room_members   (room_id, user_id, joined_at)              -- composite PK
messages       (id, room_id, sender_id, content, search_vector, created_at)
read_receipts  (user_id, room_id, last_read_message_id, updated_at)  -- composite PK
```

- `idx_messages_room_created` — B-tree on `(room_id, created_at DESC)` for cursor pagination
- `idx_messages_search` — GIN on `search_vector` for full-text search
- Trigger auto-populates `search_vector` on INSERT/UPDATE

## API Endpoints

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/auth/register` | No | Register, returns JWT |
| POST | `/api/auth/login` | No | Login, returns JWT |
| GET | `/api/users/search?q=` | Yes | Search users (min 2 chars) |
| POST | `/api/rooms` | Yes | Create room with optional members |
| GET | `/api/rooms` | Yes | List user's rooms |
| GET | `/api/rooms/discover` | Yes | List joinable rooms |
| POST | `/api/rooms/{id}/join` | Yes | Join a room |
| POST | `/api/rooms/{id}/members` | Yes | Add member |
| GET | `/api/rooms/{id}/messages` | Yes | Messages (cursor pagination) |
| GET | `/api/rooms/{id}/messages/search?q=` | Yes | Full-text search |
| GET | `/api/rooms/{id}/messages/context?messageId=` | Yes | Messages around a target |
| GET | `/api/rooms/{id}/online` | Yes | Online users |
| POST | `/api/rooms/{id}/read` | Yes | Mark messages read |
| GET | `/api/rooms/{id}/read-receipts` | Yes | Get read receipts |

**WebSocket:** Connect to `/ws` with JWT. STOMP destinations:
- Send: `/app/chat.send` — `{roomId, content}`
- Subscribe: `/topic/room.{id}` (messages), `.presence` (online/offline), `.read` (receipts)

## Setup

### Prerequisites
- Java 17+
- Node.js 18+
- PostgreSQL 16
- Redis 7

### Run Locally

```bash
# Start services (Homebrew)
brew services start postgresql@16
brew services start redis

# Create database
createdb chatterbox
psql -d chatterbox -c "CREATE USER chatterbox WITH PASSWORD 'chatterbox'; GRANT ALL ON DATABASE chatterbox TO chatterbox;"

# Backend (terminal 1)
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
# Flyway auto-runs migrations on startup

# Frontend (terminal 2)
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`

### Docker

```bash
docker-compose up
```

## Project Structure

```
backend/src/main/java/dev/harsh/chatterbox/
├── auth/           # JWT auth (register, login, filter)
├── chat/           # STOMP controller, Redis subscriber, session manager
├── config/         # Security, WebSocket, Redis, CORS, exception handler
├── exception/      # Custom exceptions (NotFound, AccessDenied, Duplicate)
├── message/        # Messages, cursor pagination, full-text search
├── presence/       # Redis TTL-based online tracking
├── readreceipt/    # Read receipts with WebSocket broadcast
├── room/           # Rooms, members, discover/join
└── user/           # User entity, search

frontend/src/
├── components/     # RoomList, MessageList, MessageInput, MessageSearch, OnlineUsers
├── context/        # AuthContext (token, user state)
├── hooks/          # useWebSocket, useAuth
└── pages/          # Login, Register, Chat
```

---

Built by Harsh Sonkar
