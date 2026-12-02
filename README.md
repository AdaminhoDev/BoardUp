# BoardUp

> 🇫🇷 [Version française](README.fr.md)

Full-stack Kanban board with real-time updates via WebSocket.

## Tech Stack

| Layer | Technology |
|-------|------------|
| Frontend | Angular 21, Angular Material, CDK Drag & Drop |
| Backend | Spring Boot 3, Spring Security, Spring Data JPA |
| Database | H2 (in-memory, development) |
| Real-time | WebSocket STOMP + SockJS |
| Auth | JWT (stateless) |
| Containerization | Docker, Docker Compose |

## Features

- **Authentication** — sign up / sign in, JWT stored in session, Angular guards
- **Projects** — create and list projects with full-text search (JPA Specifications)
- **Boards** — multiple boards per project
- **Kanban** — TODO / IN PROGRESS / DONE columns, draggable cards via CDK Drag & Drop
- **Real-time** — CARD_CREATED / CARD_MOVED / CARD_DELETED events broadcast via STOMP to all clients connected to the same board
- **Filters** — RxJS debounce, query params synced in the URL

## Architecture

```
BoardUp/
├── frontend/          # Angular 21 application
│   ├── src/app/
│   │   ├── auth/          login, register
│   │   ├── dashboard/     project list
│   │   ├── project-detail/ board list
│   │   ├── board/         Kanban view (columns + cards)
│   │   └── core/          services, models, interceptor, guards
│   ├── Dockerfile
│   └── nginx.conf
├── backend/           # Spring Boot API
│   ├── controller/    REST endpoints (/api/auth, /api/projects, /api/boards, /api/boards/:id/cards)
│   ├── service/       business logic
│   ├── repository/    JPA + Specification for search
│   ├── security/      JWT filter, SecurityConfig, CORS
│   ├── config/        WebSocket STOMP
│   └── Dockerfile
└── docker-compose.yml
```

## Running locally (development)

### Prerequisites

- Java 17+
- Maven 3.9+
- Node.js 20+
- npm 10+

### Backend

```bash
cd backend

# Create application-local.properties (git-ignored) with your JWT secret
echo "jwt.secret=your_local_secret" > src/main/resources/application-local.properties

mvn spring-boot:run
# API available at http://localhost:8080
# H2 Console: http://localhost:8080/h2-console
```

### Frontend

```bash
cd frontend
npm install
npm start
# App available at http://localhost:4200
```

## Tests

- **Backend** — access control (cards REST API and WebSocket): `mvn test` in `backend/`
- **Frontend** — sign in, sign up, route protection and dashboard: `npm test -- --watch=false` in `frontend/` (after `npm install`)

## Running with Docker

### Prerequisites

- Docker Desktop

### Start

```bash
# From the project root
JWT_SECRET=your_256bit_secret docker compose up --build
```

| Service | URL |
|---------|-----|
| Frontend | http://localhost:4200 |
| Backend API | http://localhost:8080 |

### Environment variables

| Variable | Default | Description |
|----------|---------|-------------|
| `JWT_SECRET` | — | **Required.** JWT signing key (min. 256 bits) |
| `JWT_EXPIRATION` | `86400000` | Token validity duration in ms (24h) |

You can create a `.env` file at the project root:

```env
JWT_SECRET=a_very_long_and_secure_secret
```

> **Note**: The database is H2 in-memory. All data is lost when the container stops. For persistence, replace the datasource with PostgreSQL in `application.properties`.

## REST API

```
POST   /api/auth/register
POST   /api/auth/login

GET    /api/projects
POST   /api/projects
GET    /api/projects/:id

GET    /api/projects/:id/boards
POST   /api/projects/:id/boards
GET    /api/boards/:id

GET    /api/boards/:id/cards
POST   /api/boards/:id/cards
PATCH  /api/boards/:id/cards/:cardId/move
DELETE /api/boards/:id/cards/:cardId
```

All routes except `/api/auth/**` require the `Authorization: Bearer <token>` header.

## WebSocket

SockJS connection endpoint: `http://localhost:8080/ws`

The JWT must be sent in the STOMP headers when connecting:

```
Authorization: Bearer <token>
```

The connection is rejected if the token is missing or invalid. Subscribing to `/topic/boards/:boardId` is rejected if the user does not own the board.

Real-time subscription: `/topic/boards/:boardId`

```json
{
  "type": "CARD_CREATED | CARD_MOVED | CARD_DELETED",
  "card": { "id": 1, "title": "...", "status": "TODO", "position": 0 },
  "performedBy": "username"
}
```
