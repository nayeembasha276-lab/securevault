# SecureVault – Security Practices

## 1. Introduction

SecureVault implements multiple security mechanisms to protect user accounts and sensitive credential information. The application uses Spring Security, JWT authentication, password hashing, and AES-256-GCM encryption.

## 2. Authentication

- Users authenticate using their registered email and password.
- JWT tokens are generated after successful login.
- Protected API endpoints require a valid JWT token.
- Token expiration is configured to 24 hours.

## 3. Password Security

- User passwords are stored as BCrypt password hashes.
- Plain-text passwords are not stored in the database.
- Password verification is handled securely during authentication.

## 4. Data Encryption

- AES-256-GCM is used to encrypt sensitive credential information.
- Credential usernames and passwords are encrypted before database storage.
- Encryption keys are supplied through environment variables.
- Sensitive data is decrypted only when required by authorized application operations.

## 5. Authorization

- Spring Security manages endpoint access.
- Role-based access control is implemented.
- Users can access only their own credential data.
- Administrative operations are restricted to authorized administrators.

## 6. Input Validation and Sanitization

- Input validation is used to reject invalid data.
- Input sanitization helps prevent unsafe input.
- Request data is validated before processing.

## 7. Rate Limiting

- Rate limiting is implemented to restrict excessive API requests.
- Requests exceeding the configured limit receive HTTP 429 (Too Many Requests).

## 8. Audit Logging

- Security-related activities are recorded using audit logs.
- Audit records can include action, resource information, IP address, and timestamp.
- Audit logging supports monitoring and accountability.

## 9. Error Handling

- Global exception handling provides consistent API error responses.
- Sensitive internal implementation details are not intended to be exposed to API clients.

## 10. Environment Variable Security

The application uses environment variables for sensitive configuration:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET`
- `SECUREVAULT_ENCRYPTION_KEY`

Actual secrets must never be committed to GitHub. The `.env` file is excluded from version control.

## 11. Secure Deployment

- The application is deployed using Render.
- PostgreSQL database hosting is provided by Neon.
- Docker is used for containerization.
- GitHub Actions automates build and test verification.

## 12. Conclusion

SecureVault combines authentication, authorization, encryption, input validation, rate limiting, and audit logging to protect sensitive credential information.