# Identity Service

A Spring Boot microservice that handles all identity-related operations including user registration, authentication, password management, and OTP delivery. The service integrates with a downstream Identity Provider (IdP) and dedicated Notification/SMS microservices.

---

## Features

| Endpoint | Method | Description |
|---|---|---|
| `/api/v1/identity/login` | POST | Authenticate a user and receive a JWT token |
| `/api/v1/identity/register` | POST | Register a new user account |
| `/api/v1/identity/forgot-password` | POST | Request a password reset link via email |
| `/api/v1/identity/reset-password` | POST | Reset password using the token from email |
| `/api/v1/identity/otp/send-email` | POST | Send a one-time password (OTP) via email |
| `/api/v1/identity/otp/send-sms` | POST | Send a one-time password (OTP) via SMS |
| `/api/v1/identity/otp/verify` | POST | Verify a submitted OTP code |

---

## Architecture

```
┌──────────────────────────────────────────────────────────┐
│                    Identity Service                       │
│                                                          │
│   IdentityController  ──▶  IdentityService               │
│                                │                         │
│                    ┌───────────┼───────────┐             │
│                    ▼           ▼           ▼             │
│             UserRepository  OtpRepository JwtUtil        │
│             (HashMap)       (HashMap)                    │
│                    │                                     │
│         ┌──────────┴────────────────────┐               │
│         ▼                               ▼               │
│  IdentityProviderClient         NotificationClient       │
│  (IdP - token validation,       (Email OTP / Reset)      │
│   user sync, session revoke)                             │
│                                         ▼               │
│                                    SmsClient             │
│                                    (SMS OTP)             │
└──────────────────────────────────────────────────────────┘
```

### Key Design Decisions

- **In-memory storage**: `UserRepository` and `OtpRepository` use `HashMap` as sample data storage. Replace with a real database (JPA/MongoDB) for production.
- **Password hashing**: SHA-256 with a random salt (stored as `salt:hash`). Consider BCrypt for production.
- **JWT tokens**: Signed with HMAC-SHA256. Configurable secret and expiry via `application.properties`.
- **Downstream calls**: All external communication is isolated in `client/` classes using `RestTemplate`. These can be replaced with Feign clients or WebClient.
- **OTP lifetime**: Configurable; defaults to 10 minutes. Previous OTPs for an identifier are invalidated on each new send.
- **Password reset tokens**: Random URL-safe Base64 tokens with a 30-minute validity window.

---

## Project Structure

```
src/
├── main/
│   ├── java/com/identity/identityservice/
│   │   ├── IdentityServiceApplication.java   # Spring Boot entry point
│   │   ├── config/
│   │   │   └── AppConfig.java                # RestTemplate bean
│   │   ├── controller/
│   │   │   └── IdentityController.java       # REST endpoints
│   │   ├── service/
│   │   │   ├── IdentityService.java          # Service interface
│   │   │   └── IdentityServiceImpl.java      # Business logic
│   │   ├── repository/
│   │   │   ├── UserRepository.java           # HashMap-backed user store
│   │   │   └── OtpRepository.java            # HashMap-backed OTP store
│   │   ├── model/
│   │   │   ├── User.java                     # User domain model
│   │   │   └── OtpRecord.java                # OTP record model
│   │   ├── dto/
│   │   │   ├── LoginRequest.java
│   │   │   ├── LoginResponse.java
│   │   │   ├── RegisterRequest.java
│   │   │   ├── ForgotPasswordRequest.java
│   │   │   ├── PasswordResetRequest.java
│   │   │   ├── OtpRequest.java
│   │   │   ├── OtpVerifyRequest.java
│   │   │   └── ApiResponse.java              # Generic API response wrapper
│   │   ├── client/
│   │   │   ├── IdentityProviderClient.java   # Downstream IdP calls
│   │   │   ├── NotificationClient.java       # Email notification calls
│   │   │   └── SmsClient.java               # SMS delivery calls
│   │   ├── exception/
│   │   │   ├── GlobalExceptionHandler.java
│   │   │   ├── UserNotFoundException.java
│   │   │   ├── InvalidCredentialsException.java
│   │   │   ├── UserAlreadyExistsException.java
│   │   │   ├── InvalidOtpException.java
│   │   │   └── InvalidTokenException.java
│   │   └── util/
│   │       ├── JwtUtil.java                  # JWT generation & validation
│   │       └── PasswordUtil.java             # Hashing, OTP, token generation
│   └── resources/
│       └── application.properties
└── test/
    └── java/com/identity/identityservice/
        ├── IdentityServiceApplicationTests.java
        ├── service/IdentityServiceImplTest.java
        ├── repository/RepositoryTest.java
        └── util/PasswordUtilTest.java
```

---

## Prerequisites

- Java 17+
- Maven 3.6+

---

## Getting Started

### Build

```bash
mvn clean package
```

### Run

```bash
mvn spring-boot:run
```

The service starts on **port 8080** by default.

### Run Tests

```bash
mvn test
```

---

## Configuration

All configuration is in `src/main/resources/application.properties`:

| Property | Default | Description |
|---|---|---|
| `server.port` | `8080` | HTTP port |
| `jwt.secret` | (dev default) | **Must be overridden in production** |
| `jwt.expiration-ms` | `3600000` | Token TTL in ms (1 hour) |
| `identity.provider.base-url` | `http://localhost:9090` | Downstream IdP base URL |
| `identity.provider.client-id` | `identity-service` | IdP client ID |
| `identity.provider.client-secret` | `changeme` | IdP client secret |
| `notification.service.base-url` | `http://localhost:8081` | Notification service URL |
| `notification.service.api-key` | `notification-api-key` | Notification service API key |
| `sms.service.base-url` | `http://localhost:8082` | SMS service URL |
| `sms.service.api-key` | `sms-api-key` | SMS service API key |
| `app.base-url` | `http://localhost:8080` | Used to build password reset links |

---

## API Reference

### POST `/api/v1/identity/login`

```json
{
  "usernameOrEmail": "alice",
  "password": "myPassword1!"
}
```

**Response 200**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "<jwt>",
    "tokenType": "Bearer",
    "expiresIn": 3600,
    "userId": "...",
    "username": "alice",
    "email": "alice@example.com",
    "role": "USER"
  }
}
```

---

### POST `/api/v1/identity/register`

```json
{
  "username": "alice",
  "email": "alice@example.com",
  "phone": "+12025550100",
  "password": "myPassword1!",
  "role": "USER"
}
```

**Response 201**
```json
{
  "success": true,
  "message": "User registered successfully",
  "data": { "userId": "<uuid>" }
}
```

---

### POST `/api/v1/identity/forgot-password`

```json
{ "email": "alice@example.com" }
```

**Response 200**
```json
{ "success": true, "message": "Password reset instructions sent to your email" }
```

---

### POST `/api/v1/identity/reset-password`

```json
{
  "token": "<reset-token-from-email>",
  "newPassword": "newPassword1!",
  "confirmPassword": "newPassword1!"
}
```

**Response 200**
```json
{ "success": true, "message": "Password reset successfully" }
```

---

### POST `/api/v1/identity/otp/send-email`

```json
{ "identifier": "alice@example.com" }
```

**Response 200**
```json
{ "success": true, "message": "OTP sent to email successfully" }
```

---

### POST `/api/v1/identity/otp/send-sms`

```json
{ "identifier": "+12025550100" }
```

**Response 200**
```json
{ "success": true, "message": "OTP sent via SMS successfully" }
```

---

### POST `/api/v1/identity/otp/verify`

```json
{
  "identifier": "alice@example.com",
  "otpCode": "123456"
}
```

**Response 200**
```json
{ "success": true, "message": "OTP verified successfully" }
```

---

## Health Check

```
GET /actuator/health
```

---

## Downstream Service Contracts

### Identity Provider (`identity.provider.base-url`)

| Path | Method | Purpose |
|---|---|---|
| `/auth/validate` | POST | Validate a JWT token |
| `/users/sync` | POST | Sync a new user registration |
| `/users/{userId}/sessions/revoke` | POST | Revoke all active sessions |

### Notification Service (`notification.service.base-url`)

| Path | Method | Purpose |
|---|---|---|
| `/notifications/email/otp` | POST | Send email OTP |
| `/notifications/email/password-reset` | POST | Send password reset email |

### SMS Service (`sms.service.base-url`)

| Path | Method | Purpose |
|---|---|---|
| `/sms/send` | POST | Send an SMS message |

---

## Security Notes

- **Never** commit the `jwt.secret` to source control in production. Inject it via environment variable or secrets manager.
- The HashMap-based repositories are **not thread-safe** and **not persistent**. They are for demonstration purposes only.
- Downstream client calls are wrapped with try/catch; failures are logged and, where appropriate, rethrown as `RuntimeException`.
