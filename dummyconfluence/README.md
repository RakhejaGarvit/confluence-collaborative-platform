# Confluence-like Collaborative Documentation Platform

A real-time collaborative documentation platform built with Spring Boot (backend) and React (frontend).
This application allows multiple users to create spaces, manage pages, collaborate in real-time, maintain version history, add inline comments, and enforce fine-grained page-level permissions.

## Overview

This project demonstrates the implementation of:

Stateless JWT authentication

Role-based and page-level permission control

Real-time collaboration using WebSockets (STOMP)

Version history with restore functionality

Inline comment threads

Rich text editing with structured JSON content

The goal of this project is to build an industry-level collaborative documentation system with proper backend enforcement, scalability considerations, and clean architecture.

## Tech Stack

### Backend
- Java 17
- Spring Boot 3.2.0
- Spring Security (JWT)
- Spring Data JPA
- MySQL
- Spring WebSocket + STOMP
- Lombok
- Maven

### Frontend
- React 18
- Vite
- Tailwind CSS
- React Router
- TipTap Rich Text Editor
- Zustand (State Management)
- SockJS + STOMP (WebSocket)

## Architecture
Frontend (React + TipTap)
        |
        | REST API (JWT Authentication)
        v
Backend (Spring Boot)
        |
        | JPA/Hibernate
        v
MySQL Database

WebSocket (STOMP) used for real-time collaboration

# Key Architectural Decisions

Stateless backend using JWT

Clean layered architecture (Controller → Service → Repository)

Page-level permission enforcement on backend

JSON-based content storage for rich text editor

Auto-versioning on every page update

WebSocket-based live synchronization

## Features

1. **Authentication**
   - User registration and login
   - JWT-based authentication
   - Protected routes

2. **Spaces & Pages**
   - Create and manage spaces
   - Create pages within spaces
   - Page hierarchy (parent-child relationships)

3. **Rich Text Editor**
   - TipTap editor with formatting options
   - Support for headings, bold, italic, lists, tables, code blocks
   - Content stored as JSON

4. **Real-Time Collaboration**
   - Multiple users can edit the same page simultaneously
   - WebSocket-based real-time updates
   - Auto-save every 8 seconds
   - Live content synchronization

5. **Version History**
   - Automatic version creation on updates
   - View version history
   - Restore previous versions

6. **Comments**
   - Inline comments on selected text
   - Resolve/reopen comments
   - Comment thread management

7. **Permissions**
   - Page-level permissions (READ, WRITE, COMMENT)
   - Permission-based UI restrictions
   - Backend permission enforcement

## Setup Instructions

### Prerequisites
- Java 17 or higher
- Maven 3.6+
- MySQL 8.0+
- Node.js 18+ and npm

### Database Setup

1. Create MySQL database:
```sql
CREATE DATABASE confluence_db;
```

2. Update database credentials in `backend/src/main/resources/application.yml`:
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/confluence_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
    username: root
    password: your_password
```

3. The schema will be created automatically on first run (Hibernate ddl-auto: update)

Alternatively, you can run the SQL script manually:
```bash
mysql -u root -p confluence_db < database/schema.sql
```

### Backend Setup

1. Navigate to backend directory:
```bash
cd backend
```

2. Build the project:
```bash
mvn clean install
```

3. Run the application:
```bash
mvn spring-boot:run
```

The backend will start on `http://localhost:8080`

### Frontend Setup

1. Navigate to frontend directory:
```bash
cd frontend
```

2. Install dependencies:
```bash
npm install
```

3. Start the development server:
```bash
npm run dev
```

The frontend will start on `http://localhost:5173`

## API Endpoints

### Authentication
- `POST /api/auth/register` - Register new user
- `POST /api/auth/login` - Login user

### Spaces
- `GET /api/spaces` - Get all spaces
- `GET /api/spaces/{id}` - Get space by ID
- `POST /api/spaces` - Create space
- `PUT /api/spaces/{id}` - Update space
- `DELETE /api/spaces/{id}` - Delete space

### Pages
- `GET /api/pages/{id}` - Get page by ID
- `GET /api/pages/space/{spaceId}` - Get all pages in space
- `GET /api/pages/space/{spaceId}/root` - Get root pages
- `POST /api/pages` - Create page
- `PUT /api/pages/{id}` - Update page
- `DELETE /api/pages/{id}` - Delete page

### Comments
- `GET /api/comments/page/{pageId}` - Get comments for page
- `POST /api/comments` - Create comment
- `PUT /api/comments/{id}/resolve` - Resolve comment
- `PUT /api/comments/{id}/reopen` - Reopen comment
- `DELETE /api/comments/{id}` - Delete comment

### Versions
- `GET /api/pages/{pageId}/versions` - Get page versions
- `GET /api/pages/{pageId}/versions/{versionNumber}` - Get specific version
- `POST /api/pages/{pageId}/versions/{versionNumber}/restore` - Restore version

## WebSocket

- Endpoint: `/ws`
- Topic: `/topic/page/{pageId}`
- Message destination: `/app/page.update`

## Project Structure

```
.
├── backend/
│   ├── src/
│   │   └── main/
│   │       ├── java/com/confluence/
│   │       │   ├── controller/     # REST controllers
│   │       │   ├── service/        # Business logic
│   │       │   ├── repository/     # Data access
│   │       │   ├── entity/         # JPA entities
│   │       │   ├── dto/            # Data transfer objects
│   │       │   ├── security/       # Security configuration
│   │       │   ├── websocket/      # WebSocket handlers
│   │       │   └── exception/      # Exception handlers
│   │       └── resources/
│   │           └── application.yml
│   └── pom.xml
├── frontend/
│   ├── src/
│   │   ├── api/                    # API clients
│   │   ├── components/             # React components
│   │   ├── pages/                  # Page components
│   │   ├── editor/                 # Editor components
│   │   ├── store/                  # State management
│   │   ├── websocket/              # WebSocket client
│   │   └── App.jsx
│   ├── package.json
│   └── vite.config.js
└── database/
    └── schema.sql
```

## Usage

1. Start MySQL database
2. Start backend server (`mvn spring-boot:run`)
3. Start frontend server (`npm run dev`)
4. Navigate to `http://localhost:5173`
5. Register a new account or login
6. Create a space
7. Create pages within the space
8. Start editing and collaborating!

## Notes

- JWT secret key should be changed in production (in `application.yml`)
- Auto-save interval is set to 8 seconds
- WebSocket reconnects automatically on connection loss
- Version history is created automatically on each page update
- Page creator and space owner have full permissions by default

## License

MIT
