# BoardUp

> 🇬🇧 [English version](README.md)

Application Kanban full-stack avec temps réel via WebSocket.

## Stack technique

| Couche | Technologie |
|--------|-------------|
| Frontend | Angular 21, Angular Material, CDK Drag & Drop |
| Backend | Spring Boot 3, Spring Security, Spring Data JPA |
| Base de données | H2 (in-memory, développement) |
| Temps réel | WebSocket STOMP + SockJS |
| Auth | JWT (stateless) |
| Conteneurisation | Docker, Docker Compose |

## Fonctionnalités

- **Authentification** — inscription / connexion, JWT stocké en session, guards Angular
- **Projets** — création, liste avec recherche full-text (JPA Specifications)
- **Boards** — plusieurs tableaux par projet
- **Kanban** — colonnes TODO / EN COURS / TERMINÉ, cartes déplaçables par drag & drop (CDK)
- **Temps réel** — événements CARD_CREATED / CARD_MOVED / CARD_DELETED propagés via STOMP à tous les clients connectés au même board
- **Filtres** — debounce RxJS, query params synchronisés dans l'URL

## Architecture

```
BoardUp/
├── frontend/          # Application Angular 21
│   ├── src/app/
│   │   ├── auth/          login, register
│   │   ├── dashboard/     liste des projets
│   │   ├── project-detail/ liste des boards
│   │   ├── board/         vue Kanban (colonnes + cartes)
│   │   └── core/          services, modèles, intercepteur, guards
│   ├── Dockerfile
│   └── nginx.conf
├── backend/           # API Spring Boot
│   ├── controller/    REST endpoints (/api/auth, /api/projects, /api/boards, /api/boards/:id/cards)
│   ├── service/       logique métier
│   ├── repository/    JPA + Specification pour la recherche
│   ├── security/      JWT filter, SecurityConfig, CORS
│   ├── config/        WebSocket STOMP
│   └── Dockerfile
└── docker-compose.yml
```

## Lancement en local (développement)

### Prérequis

- Java 17+
- Maven 3.9+
- Node.js 20+
- npm 10+

### Backend

```bash
cd backend

# Créer application-local.properties (git-ignoré) avec votre secret JWT
echo "jwt.secret=votre_secret_local" > src/main/resources/application-local.properties

mvn spring-boot:run
# API disponible sur http://localhost:8080
# Console H2 : http://localhost:8080/h2-console
```

### Frontend

```bash
cd frontend
npm install
npm start
# App disponible sur http://localhost:4200
```

## Tests

- **Backend** — contrôle d'accès (API REST des cartes et WebSocket) : `mvn test` dans `backend/`
- **Frontend** — connexion, inscription, protection des routes et dashboard : `npm test -- --watch=false` dans `frontend/` (après `npm install`)

## Lancement avec Docker

### Prérequis

- Docker Desktop

### Démarrage

```bash
# À la racine du projet
JWT_SECRET=votre_secret_256bits docker compose up --build
```

| Service | URL |
|---------|-----|
| Frontend | http://localhost:4200 |
| Backend API | http://localhost:8080 |

### Variables d'environnement

| Variable | Défaut | Description |
|----------|--------|-------------|
| `JWT_SECRET` | — | **Obligatoire.** Clé de signature JWT (min. 256 bits) |
| `JWT_EXPIRATION` | `86400000` | Durée de validité du token en ms (24h) |

Vous pouvez créer un fichier `.env` à la racine :

```env
JWT_SECRET=un_secret_tres_long_et_securise
```

> **Note** : La base de données est H2 in-memory. Toutes les données sont perdues à l'arrêt du conteneur. Pour de la persistance, remplacer la datasource par PostgreSQL dans `application.properties`.

## API REST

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

Toutes les routes sauf `/api/auth/**` requièrent le header `Authorization: Bearer <token>`.

## WebSocket

Point de connexion SockJS : `http://localhost:8080/ws`

Le token JWT doit être transmis dans les headers STOMP au moment de la connexion :

```
Authorization: Bearer <token>
```

La connexion est refusée si le token est absent ou invalide. L'abonnement à `/topic/boards/:boardId` est refusé si l'utilisateur n'est pas propriétaire du board.

Abonnement temps réel : `/topic/boards/:boardId`

```json
{
  "type": "CARD_CREATED | CARD_MOVED | CARD_DELETED",
  "card": { "id": 1, "title": "...", "status": "TODO", "position": 0 },
  "performedBy": "username"
}
```
