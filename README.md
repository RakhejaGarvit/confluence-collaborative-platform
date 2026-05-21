# Real-Time Team Collaboration Platform

A full-stack real-time collaboration platform where multiple users can create workspaces, manage documents, collaborate in real-time, and manage access permissions with role-based access control.

## Tech Stack

| Layer | Technology |
|-------|-----------|
| **Backend** | Java 17, Spring Boot 3.2, Spring Security, Spring Data JPA |
| **Authentication** | JWT (Access + Refresh Tokens), BCrypt Password Hashing |
| **Database** | MySQL 8.0, Hibernate ORM |
| **Real-Time** | WebSocket (STOMP + SockJS) |
| **Frontend** | React 18, Vite, TailwindCSS, Zustand, TipTap Editor |
| **API** | RESTful APIs with standardized `ApiResponse<T>` wrapper |

---

## Architecture Diagram

```mermaid
graph TB
    subgraph Client
        React["React Frontend<br/>(Vite + TailwindCSS)"]
        WS_Client["WebSocket Client<br/>(SockJS + STOMP)"]
    end

    subgraph "Spring Boot Backend"
        subgraph "Security Layer"
            JWT["JWT Auth Filter"]
            SC["Security Config"]
        end

        subgraph "API Layer"
            AC["Auth Controller"]
            WC["Workspace Controller"]
            DC["Document Controller"]
            CC["Comment Controller"]
            DVC["Version Controller"]
            ARC["Access Request Controller"]
        end

        subgraph "Service Layer (Interface + Impl)"
            AS["AuthService / AuthServiceImpl"]
            WS["WorkspaceService / WorkspaceServiceImpl"]
            DS["DocumentService / DocumentServiceImpl"]
            DPS["DocumentPermissionService / Impl"]
            CS["CommentService / CommentServiceImpl"]
            DVS["DocumentVersionService / Impl"]
            ARS["AccessRequestService / Impl"]
            NS["NotificationService / Impl"]
        end

        subgraph "Data Layer"
            Mapper["Mapper Layer"]
            Repo["JPA Repositories"]
        end

        subgraph "WebSocket Layer"
            WSConfig["WebSocket Config"]
            DWSC["Document WS Controller"]
            PS["Presence Service"]
        end
    end

    subgraph "Database"
        MySQL["MySQL 8.0"]
    end

    React -->|"REST API (JWT)"| JWT
    WS_Client -->|"STOMP/SockJS"| WSConfig
    JWT --> AC & WC & DC & CC & DVC & ARC
    AC --> AS
    WC --> WS
    DC --> DS
    CC --> CS
    DVC --> DVS
    ARC --> ARS
    DS --> DPS
    DS --> NS
    WS & DS & CS & DVS & ARS --> Mapper
    Mapper --> Repo
    Repo --> MySQL
    DWSC --> PS
    DS -->|"Real-time updates"| DWSC
```

---

## Database Schema

```mermaid
erDiagram
    USERS {
        bigint id PK
        varchar username UK
        varchar email UK
        varchar password
        varchar full_name
        enum role
        boolean is_online
        timestamp last_seen
        timestamp created_at
        timestamp updated_at
    }

    WORKSPACES {
        bigint id PK
        varchar name
        varchar workspace_key UK
        text description
        bigint owner_id FK
        timestamp created_at
        timestamp updated_at
    }

    DOCUMENTS {
        bigint id PK
        varchar title
        json content
        bigint workspace_id FK
        bigint parent_id FK
        bigint owner_id FK
        bigint created_by FK
        bigint updated_by FK
        bigint last_edited_by FK
        timestamp last_edited_at
        timestamp created_at
        timestamp updated_at
    }

    DOCUMENT_PERMISSIONS {
        bigint id PK
        bigint document_id FK
        bigint user_id FK
        enum permission_level
        timestamp created_at
    }

    DOCUMENT_VERSIONS {
        bigint id PK
        bigint document_id FK
        int version_number
        json content
        varchar title
        bigint created_by FK
        timestamp created_at
    }

    COMMENTS {
        bigint id PK
        bigint document_id FK
        text content
        text selected_text
        int start_offset
        int end_offset
        bigint created_by FK
        boolean resolved
        timestamp resolved_at
        bigint resolved_by FK
    }

    ACCESS_REQUESTS {
        bigint id PK
        bigint document_id FK
        bigint requested_by FK
        bigint admin_id FK
        enum requested_role
        enum granted_role
        enum status
        timestamp created_at
    }

    USERS ||--o{ WORKSPACES : "owns"
    USERS ||--o{ DOCUMENTS : "creates"
    WORKSPACES ||--o{ DOCUMENTS : "contains"
    DOCUMENTS ||--o{ DOCUMENTS : "parent"
    DOCUMENTS ||--o{ DOCUMENT_PERMISSIONS : "has"
    DOCUMENTS ||--o{ DOCUMENT_VERSIONS : "versioned"
    DOCUMENTS ||--o{ COMMENTS : "has"
    DOCUMENTS ||--o{ ACCESS_REQUESTS : "receives"
    USERS ||--o{ DOCUMENT_PERMISSIONS : "granted"
    USERS ||--o{ COMMENTS : "writes"
    USERS ||--o{ ACCESS_REQUESTS : "requests"
```

---

## Authentication Flow

```mermaid
sequenceDiagram
    participant Client
    participant API
    participant JWTFilter
    participant AuthService
    participant DB

    Note over Client, DB: Registration
    Client->>API: POST /api/auth/register
    API->>AuthService: register(request)
    AuthService->>DB: Save user (BCrypt hash)
    AuthService-->>API: Generate JWT tokens
    API-->>Client: { accessToken, refreshToken, user }

    Note over Client, DB: Login
    Client->>API: POST /api/auth/login
    API->>AuthService: authenticate(credentials)
    AuthService->>DB: Validate user
    AuthService-->>API: Generate JWT tokens
    API-->>Client: { accessToken, refreshToken, user }

    Note over Client, DB: Authenticated Request
    Client->>JWTFilter: GET /api/documents (Bearer token)
    JWTFilter->>JWTFilter: Validate & extract claims
    JWTFilter->>API: Forward authenticated request
    API->>DB: Query data
    API-->>Client: ApiResponse { success, data }

    Note over Client, DB: Token Refresh
    Client->>API: POST /api/auth/refresh
    API->>AuthService: validate refresh token
    AuthService-->>API: New access token
    API-->>Client: { accessToken }
```

---

## Role-Based Access Control (RBAC)

| Action | Admin | Editor | Viewer |
|--------|-------|--------|--------|
| Create Document | ✅ | ✅ | ❌ |
| Edit Document | ✅ | ✅ | ❌ |
| Delete Document | ✅ | ❌ | ❌ |
| View Document | ✅ | ✅ | ✅ |

- **Admin**: Document creator/owner. Full permissions.
- **Editor**: Can create and edit documents. Granted via access requests.
- **Viewer**: Read-only access. Granted via access requests.

---

## API Documentation

### Authentication
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/register` | Register a new user |
| POST | `/api/auth/login` | Login and get JWT tokens |
| POST | `/api/auth/refresh` | Refresh access token |

### Workspaces
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/workspaces` | List all workspaces |
| GET | `/api/workspaces/{id}` | Get workspace by ID |
| GET | `/api/workspaces/key/{key}` | Get workspace by key |
| POST | `/api/workspaces` | Create workspace |
| PUT | `/api/workspaces/{id}` | Update workspace |
| DELETE | `/api/workspaces/{id}` | Delete workspace |

### Documents
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/documents/{id}` | Get document by ID |
| GET | `/api/documents/workspace/{id}` | List documents in workspace |
| GET | `/api/documents/workspace/{id}/root` | List root documents |
| GET | `/api/documents/parent/{id}` | List child documents |
| GET | `/api/documents/search?q=` | Search documents |
| POST | `/api/documents` | Create document |
| PUT | `/api/documents/{id}` | Update document |
| DELETE | `/api/documents/{id}` | Delete document (Admin only) |

### Comments
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/comments/document/{id}` | List comments |
| POST | `/api/comments` | Create comment |
| PUT | `/api/comments/{id}/resolve` | Resolve comment |
| PUT | `/api/comments/{id}/reopen` | Reopen comment |
| DELETE | `/api/comments/{id}` | Delete comment |

### Versions
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/documents/{id}/versions` | List version history |
| GET | `/api/documents/{id}/versions/{num}` | Get specific version |
| POST | `/api/documents/{id}/versions/{num}/restore` | Restore version |

### Access Requests
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/documents/{id}/request-access` | Request access |
| GET | `/api/documents/{id}/access-requests` | List pending requests (Admin) |
| POST | `/api/access-requests/{id}/approve` | Approve request |
| POST | `/api/access-requests/{id}/reject` | Reject request |
| GET | `/api/access-requests/my-pending` | My incoming requests |
| GET | `/api/access-requests/my-requests` | My outgoing requests |

### API Response Format
All endpoints return a standardized response:
```json
{
  "success": true,
  "message": "Success",
  "data": { ... },
  "timestamp": "2024-01-15T10:30:00"
}
```

---

## WebSocket Events

| Topic | Event Type | Description |
|-------|-----------|-------------|
| `/topic/document/{id}` | `content` | Document content update |
| `/topic/document/{id}` | `title` | Title change |
| `/topic/document/{id}` | `TYPING` | User typing indicator |
| `/topic/document/{id}` | `ACCESS_REVOKED` | Access revoked notification |
| `/topic/document/{id}` | `ACCESS_UPDATED` | Permission changed |
| `/topic/document/{id}/viewers` | — | Current viewers list |
| `/topic/notifications/{userId}` | — | User notifications |

**Connection**: `ws://localhost:8080/ws` (SockJS)
**Message Prefix**: `/app/document.update`

---

## Setup Instructions

### Prerequisites
- Java 17+
- Node.js 18+
- MySQL 8.0+
- Maven 3.8+

### Database Setup
```bash
mysql -u root -p < database/schema.sql
```

### Backend
```bash
cd backend
./mvnw clean install -DskipTests
./mvnw spring-boot:run
```
Backend runs on `http://localhost:8080`

### Frontend
```bash
cd frontend
npm install
npm run dev
```
Frontend runs on `http://localhost:5173`

---

## Project Structure

```
├── backend/
│   └── src/main/java/com/collaboration/
│       ├── config/          # Application configuration
│       ├── controller/      # REST API controllers
│       ├── dto/
│       │   ├── request/     # Input DTOs with validation
│       │   └── response/    # Output DTOs + ApiResponse wrapper
│       ├── entity/          # JPA entities
│       ├── exception/       # Custom exceptions + global handler
│       ├── mapper/          # Entity ↔ DTO mappers
│       ├── repository/      # JPA repositories
│       ├── security/        # JWT, SecurityConfig, auth filter
│       ├── service/         # Service interfaces (contracts)
│       │   └── impl/        # Service implementations (business logic)
│       └── websocket/       # WebSocket config + controllers
├── frontend/
│   └── src/
│       ├── api/             # Axios API clients
│       ├── components/      # Reusable components
│       ├── editor/          # TipTap rich text editor
│       ├── pages/           # Route pages
│       ├── store/           # Zustand state management
│       └── websocket/       # STOMP WebSocket client
└── database/
    └── schema.sql           # Database schema
```

---

## Challenges Faced

1. **Real-Time Conflict Resolution**: Managing concurrent edits from multiple users required debounced content sync and last-write-wins strategy via WebSocket STOMP messaging.

2. **Permission System Design**: Designing a flexible RBAC system that maps cleanly to the Admin/Editor/Viewer matrix while supporting document-level granularity required careful entity design with the `DocumentPermission` entity.

3. **JWT + WebSocket Authentication**: Integrating JWT-based authentication with STOMP WebSocket connections required passing the Bearer token in STOMP connect headers and handling session-based presence tracking.

4. **Auto-Save + Version History**: Implementing auto-save (every 8 seconds) while maintaining version history required careful coordination to avoid excessive version creation and content conflicts.

5. **Frontend State Synchronization**: Keeping the frontend state synchronized between REST API responses (wrapped in `ApiResponse<T>`) and WebSocket real-time updates required careful data unwrapping logic.

---

## Scaling Considerations

1. **Database**: Add read replicas for query-heavy operations. Implement connection pooling with HikariCP (already configured via Spring Boot).

2. **WebSocket**: Replace the in-memory simple broker with an external message broker (RabbitMQ/Redis Pub-Sub) for horizontal scaling across multiple server instances.

3. **Caching**: Add Redis caching layer for frequently accessed documents and user sessions to reduce database load.

4. **Search**: Replace LIKE-based search with Elasticsearch for full-text search across document content.

5. **File Storage**: Integrate S3-compatible object storage for document attachments and media files.

6. **Load Balancing**: Deploy behind a load balancer with sticky sessions for WebSocket connections, or use a shared session store.

---

## Future Improvements

- **Redis Caching** for session management and frequently accessed data
- **Elasticsearch** for full-text document search
- **File Attachments** with S3 storage
- **CI/CD Pipeline** with GitHub Actions
- **Docker & Kubernetes** deployment
- **API Rate Limiting** for abuse prevention
- **Markdown Editor** alternative to TipTap
- **Audit Logs** for compliance and tracking
- **Email Notifications** for access request updates
- **Collaborative Cursors** showing other users' cursor positions
