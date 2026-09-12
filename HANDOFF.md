# ChatterBox — Session Handoff

> Updated: 2026-09-12 (Session 3). For the next Claude session to pick up where we left off.

## What This Project Is

Real-time chat application (WhatsApp/Slack-style backend + minimal React frontend). Part of Harsh's career switch plan from SDET → Backend SDE. See `docs/project-spec-chat-service.md` in the `share` repo for original spec, and `BUILD_SPEC.md` in this repo for the detailed build plan.

## Current State — What's Done

### Backend (44 Java files, compiles clean)

| Package | Files | Status |
|---------|-------|--------|
| `auth/` | AuthController, AuthService, JwtProvider, JwtAuthFilter, DTOs | **Working** — register + login return JWT + userId |
| `user/` | User, UserRepository (with search), UserService, UserController | **Working** — includes `GET /api/users/search?q=` |
| `room/` | Room, RoomMember, RoomMemberId, repos, RoomService, RoomController, DTOs | **Working** — create, list, discover, join, add member |
| `message/` | Message, repo, MessageService (cursor pagination + Redis publish), MessageController, DTOs | **Working** |
| `chat/` | ChatController (STOMP + membership enforcement), RedisMessageSubscriber, WebSocketSessionManager | **Working** — verifies sender is room member before accepting |
| `presence/` | PresenceService (Redis TTL), PresenceController | **Working** — integrated with WebSocket connect/disconnect |
| `readreceipt/` | ReadReceipt, ReadReceiptId, ReadReceiptRepository, ReadReceiptService, ReadReceiptController | **Working** — mark read, get receipts, broadcasts via WebSocket |
| `exception/` | ResourceNotFoundException, AccessDeniedException, DuplicateResourceException | **Working** |
| `config/` | SecurityConfig, CorsConfig, RedisConfig, WebSocketConfig, GlobalExceptionHandler | **Working** — proper HTTP status codes per exception type |

**Tech:** Java 17, Spring Boot 3.2.5, Maven, PostgreSQL 16, Redis 7 (both via Homebrew, NOT Docker), Flyway, JWT (jjwt 0.12.6), STOMP over SockJS.

### Frontend (React 18 + Vite, builds clean)

| Component | Status |
|-----------|--------|
| Login/Register pages | **Working** |
| Chat page (3-column layout) | **Working** |
| RoomList (+ New Room, Discover, Join) | **Working** — includes user search + member selection on create |
| MessageList with read receipt ticks | **Working** — ✓ sent, ✓✓ blue = read by others |
| MessageInput | **Working** |
| OnlineUsers | **Working** |
| WebSocket hook (SockJS + STOMP) | **Working** — subscribes to messages, presence, read receipts |
| Auth context + axios interceptor | **Working** — stores token, username, userId |
| Dark theme CSS | **Done** |

### Infrastructure

| Item | Status |
|------|--------|
| `pom.xml` | Maven with all deps |
| `docker-compose.yml` | PostgreSQL + Redis + backend + frontend |
| `.gitignore` | Covers Java/Maven + Node + IDE |
| `README.md` | Basic with architecture diagram |
| Flyway migration `V1__init_schema.sql` | All 5 tables (users, rooms, room_members, messages, read_receipts) + indexes |
| Git repo initialized | **Not committed yet** |

## Known Issues

- **No initial git commit yet** — All files are untracked.

## What Needs To Be Done Next

### Phase C — Standout Feature (pick one)
These make the project not "another chat app" in interviews:
1. **Message delivery states** (sent → delivered → read) with WebSocket acknowledgments
2. **Full-text message search** using PostgreSQL tsvector
3. **Rate limiting per user per room** (Redis-based)

### Phase D — Deploy to AWS
User has AWS access with free tokens. Plan:
- EC2 or ECS for backend
- RDS PostgreSQL (free tier)
- ElastiCache Redis (or Redis on EC2)
- Frontend: S3 + CloudFront or serve from same EC2
- Get a working URL for resume

### Phase E — README & Resume
1. Architecture diagram (ASCII or draw.io)
2. Screen recording / GIF of real-time chat demo
3. Setup instructions that actually work
4. Resume bullet points (see bottom of `BUILD_SPEC.md`)

## How To Run Locally

```bash
# Start services (already installed via Homebrew)
brew services start postgresql@16
brew services start redis

# Backend (terminal 1)
cd /Users/2438056/Projects/Personal/chatterbox/backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Frontend (terminal 2)
cd /Users/2438056/Projects/Personal/chatterbox/frontend
npm run dev

# Open http://localhost:5173
```

Database `chatterbox` with user `chatterbox`/`chatterbox` already exists. Tables auto-created by Flyway.

## Key Files to Read First

- `BUILD_SPEC.md` — full spec with API, schema, architecture, build phases
- `backend/src/main/java/dev/harsh/chatterbox/config/SecurityConfig.java` — auth + CORS config
- `backend/src/main/java/dev/harsh/chatterbox/config/WebSocketConfig.java` — STOMP setup + JWT validation on connect
- `backend/src/main/java/dev/harsh/chatterbox/config/GlobalExceptionHandler.java` — centralized error handling
- `backend/src/main/java/dev/harsh/chatterbox/chat/ChatController.java` — STOMP message handler with membership check
- `backend/src/main/java/dev/harsh/chatterbox/chat/RedisMessageSubscriber.java` — Redis → WebSocket broadcast
- `backend/src/main/java/dev/harsh/chatterbox/message/MessageService.java` — message save + Redis publish
- `backend/src/main/java/dev/harsh/chatterbox/readreceipt/ReadReceiptService.java` — read receipts + WebSocket broadcast
- `backend/src/main/java/dev/harsh/chatterbox/exception/` — custom exception classes
- `frontend/src/hooks/useWebSocket.js` — STOMP client
- `frontend/src/pages/Chat.jsx` — main chat page wiring (messages, presence, read receipts)
- `frontend/src/components/MessageList.jsx` — message display + read receipt ticks
- `frontend/src/components/RoomList.jsx` — room list + create with members + discover/join

## API Endpoints Summary

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/auth/register` | No | Register, returns JWT + userId |
| POST | `/api/auth/login` | No | Login, returns JWT + userId |
| GET | `/api/users/search?q=` | Yes | Search users by username (min 2 chars) |
| POST | `/api/rooms` | Yes | Create room with optional memberIds |
| GET | `/api/rooms` | Yes | List rooms user is a member of |
| GET | `/api/rooms/discover` | Yes | List rooms user is NOT a member of |
| GET | `/api/rooms/{id}` | Yes | Get room details |
| POST | `/api/rooms/{id}/join` | Yes | Join a room |
| POST | `/api/rooms/{id}/members` | Yes | Add a member to room |
| GET | `/api/rooms/{id}/messages` | Yes | Get messages (cursor pagination) |
| GET | `/api/rooms/{id}/online` | Yes | Get online users in room |
| POST | `/api/rooms/{id}/read` | Yes | Mark messages as read `{messageId}` |
| GET | `/api/rooms/{id}/read-receipts` | Yes | Get read receipts for room |

**WebSocket:** Connect to `/ws` with JWT. STOMP destinations:
- Send: `/app/chat.send` `{roomId, content}`
- Subscribe: `/topic/room.{id}` (messages), `/topic/room.{id}.presence` (online/offline), `/topic/room.{id}.read` (read receipts)

## Context About the User

- Harsh Sonkar, SDET at Cognizant (14 months, 7 LPA), switching to Backend SDE at product-based companies (target 10-22 LPA)
- Knows Spring Boot and React, can understand and explain agent-generated code
- Prefers extremely concise communication, small daily tasks, assignment-style accountability
- 8-week prep plan starts Sep 14. This is Project 1 of 2 (Project 2: "Kronos" task scheduler)
- All career docs are in `/Users/2438056/Projects/Personal/share/docs/`
