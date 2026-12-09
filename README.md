# SecureVault – RESTful Credential Management API

SecureVault is a secure RESTful API built using Java and Spring Boot for managing user credentials. It provides authentication, authorization, encrypted credential storage, category management, and audit logging.

## Live Application

- **Backend URL:** https://securevault-wp2z.onrender.com
- **Swagger UI:** https://securevault-wp2z.onrender.com/swagger-ui/index.html
- **OpenAPI JSON:** https://securevault-wp2z.onrender.com/v3/api-docs
- **Health Check:** https://securevault-wp2z.onrender.com/actuator/health

## Tech Stack

- Java 21
- Spring Boot 4.2.0
- Spring Security
- Spring Data JPA
- PostgreSQL (Neon)
- JWT Authentication
- AES-256-GCM Encryption
- Maven
- Docker
- Docker Compose
- GitHub Actions
- Render
- Swagger / OpenAPI
- JUnit and Mockito

## Features

### 1. Authentication and Authorization
- User registration and login.
- JWT-based authentication.
- Role-based access control.
- Secure password hashing.

### 2. Credential Management
- Create and manage credentials.
- Encrypted username and password storage.
- Secure notes storage.
- User-specific credential access.

### 3. Category Management
- Create and manage categories.
- Support for parent and child categories.
- User-specific category ownership.

### 4. Security
- AES-256-GCM encryption for sensitive credential data.
- JWT authentication.
- Input validation and sanitization.
- API rate limiting.
- Global exception handling.

### 5. Audit Logging
- Records security-related activities.
- Stores action, resource, and request-related information.

### 6. API Documentation
- Interactive Swagger UI.
- OpenAPI specification.
- Postman API collection.

## Project Structure

```text
securevault/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/securevault/
│   │   └── resources/
│   │       └── application.properties
│   └── test/
├── docs/
│   ├── postman/
│   │   └── SecureVault REST API.postman_collection.json
│   ├── ER-Diagram.png
│   ├── SECURITY.md
│   └── Architecture.md
├── .github/
│   └── workflows/
├── Dockerfile
├── docker-compose.yml
├── .dockerignore
├── .env.example
├── pom.xml
└── README.md
```

## Prerequisites

- Java 21
- Maven
- PostgreSQL database
- Git
- Docker (optional)

## Environment Variables

Configure the following environment variables before running the application:

| Variable | Description |
|---|---|
| DB_URL | PostgreSQL database connection URL |
| DB_USERNAME | Database username |
| DB_PASSWORD | Database password |
| JWT_SECRET | Secret key used for JWT signing |
| SECUREVAULT_ENCRYPTION_KEY | Encryption key for sensitive data |
| PORT | Application port (optional; defaults to 8080) |

**Important:** Never commit actual credentials, passwords, JWT secrets, or encryption keys to GitHub.

## Run Locally

### 1. Clone the repository

```bash
git clone https://github.com/nayeembasha276-lab/securevault.git
```

### 2. Navigate to the project

```bash
cd securevault
```

### 3. Configure environment variables

Set the required environment variables using your local environment or `.env` configuration.

Use `.env.example` as a reference.

### 4. Build the application

Windows:

```bash
mvnw.cmd clean package
```

Linux / macOS:

```bash
./mvnw clean package
```

### 5. Run the application

Windows:

```bash
mvnw.cmd spring-boot:run
```

Linux / macOS:

```bash
./mvnw spring-boot:run
```

The application runs on port 8080 by default.

## Docker Deployment

Build the Docker image:

```bash
docker build -t securevault .
```

Run using Docker Compose:

```bash
docker compose up -d --build
```

Stop the containers:

```bash
docker compose down
```

## API Documentation

Swagger UI provides interactive API documentation and allows users to explore and test available endpoints.

**Swagger URL:**  
https://securevault-wp2z.onrender.com/swagger-ui/index.html

## Testing

The project includes automated tests for application components, services, security, and exception handling.

Run tests:

```bash
mvnw.cmd test
```

Generate the test coverage report:

```bash
mvnw.cmd clean verify
```

If JaCoCo is configured, its coverage report is generated under:

```text
target/site/jacoco/index.html
```

## CI/CD

GitHub Actions is configured to automate the build, test, and Docker image build process.

The workflow helps verify application changes before they are merged into the main branch.

## Deployment

The application is deployed on Render and uses a Neon PostgreSQL database.

- Hosting: Render
- Database: Neon PostgreSQL
- Containerization: Docker
- CI/CD: GitHub Actions

## Documentation

Additional project documentation is available in the `docs/` directory:

- ER Diagram
- Postman API Collection
- Security Practices
- System Architecture

## Author

**Nayeem Basha**

GitHub: https://github.com/nayeembasha276-lab

## License

This project was developed as part of the Code-A-Nova SecureVault assignment.