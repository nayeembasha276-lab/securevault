# SecureVault – System Architecture

## 1. Overview

SecureVault follows a layered architecture using Java 21 and Spring Boot. It provides REST APIs for authentication, credential management, category management, and audit logging.

## 2. Technology Stack

- **Backend:** Java 21, Spring Boot 4.2.0
- **Security:** Spring Security, JWT
- **Encryption:** AES-256-GCM
- **Database:** PostgreSQL (Neon)
- **ORM:** Spring Data JPA, Hibernate
- **API Documentation:** Swagger / OpenAPI
- **Testing:** JUnit, Mockito
- **Containerization:** Docker
- **CI/CD:** GitHub Actions
- **Deployment:** Render

## 3. Application Architecture

The application is organized into the following layers:

### Controller Layer
- Handles incoming HTTP requests.
- Exposes REST API endpoints.
- Returns appropriate HTTP responses.

### Service Layer
- Contains business logic.
- Handles authentication and credential operations.
- Coordinates data processing and security operations.

### Repository Layer
- Communicates with the PostgreSQL database.
- Uses Spring Data JPA for database operations.

### Entity Layer
- Represents database tables.
- Defines relationships between users, credentials, categories, and audit logs.

### Security Layer
- Handles JWT authentication.
- Applies authorization rules.
- Enforces access restrictions.

## 4. Request Flow

1. Client sends an HTTP request.
2. Spring Security processes the request.
3. JWT authentication filter validates the token for protected endpoints.
4. Controller receives the request.
5. Service layer executes business logic.
6. Repository layer communicates with PostgreSQL.
7. The response is returned to the client.

## 5. Database Design

SecureVault contains the following main entities:

- **User:** Stores user account information.
- **Credential:** Stores encrypted credential information.
- **Category:** Organizes credentials into categories.
- **AuditLog:** Records application activities.

### Entity Relationships

- One User can own multiple Credentials.
- One User can create multiple Categories.
- One User can have multiple Audit Logs.
- One Category can contain multiple Credentials.
- Categories support parent-child relationships.

Refer to `ER-Diagram.png` for the database entity relationship diagram.

## 6. Deployment Architecture

- Application source code is maintained in GitHub.
- Docker packages the application.
- GitHub Actions performs automated build and test verification.
- Render hosts the Spring Boot application.
- Neon PostgreSQL provides the database.

## 7. API Documentation

Swagger UI provides interactive documentation for available REST API endpoints.

Live Swagger URL:

https://securevault-wp2z.onrender.com/swagger-ui/index.html

## 8. Conclusion

SecureVault uses a layered Spring Boot architecture with separate responsibilities for request handling, business logic, data access, and security. Docker, GitHub Actions, Render, and Neon support its deployment workflow.