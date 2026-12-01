# ShareWay - Driver Management Service

Driver Management microservice of **ShareWay**, a university platform for scheduled shared rides with verified drivers.
It covers user registration with email verification, login with an optional second factor by email, driver registration
and document verification, vehicles and driver availability.

## Tech stack

- Java 25, Spring Boot 4.1 (Spring Framework 7, Spring Security 7, Hibernate 7, Jackson 3)
- PostgreSQL 16 (H2 in memory for tests)
- JWT (jjwt), springdoc-openapi 3 (Swagger UI)
- Brevo transactional email API for the one-time codes (Spring `RestClient`)
- Cucumber 7 + JUnit Platform, MockMvc

## Architecture

Layered DDD layout under `com.fundatech.shareway.drivermanagement`:

| Package | Responsibility |
|---|---|
| `interfaces.rest` | REST controllers and request/response DTOs (`record`s with Bean Validation) |
| `application` | Application services that orchestrate the use cases |
| `domain.model` | Aggregates, entities and enums |
| `domain.event` | Domain events |
| `domain.repository` | Ports the domain needs (repositories, storage) |
| `infrastructure.persistence` | Spring Data JPA repositories + adapters implementing the domain ports |
| `infrastructure.messaging` | Domain event publishing on top of Spring application events |
| `infrastructure.storage` | Local disk storage for driver documents |
| `infrastructure.security` | JWT issuing/validation, the authentication filter and the one-time code HMAC |
| `infrastructure.email` | Email adapters (Brevo, console for development) and the Spanish HTML templates |
| `infrastructure.config` | Security, CORS and OpenAPI configuration |
| `shared.exception` | Global exception handler and shared exceptions |

> **Pragmatic shortcut:** domain entities carry JPA annotations instead of having separate persistence models.
> This keeps the code small; the domain still talks to persistence only through the ports in `domain.repository`.

## Running locally

Prerequisites: JDK 25 and Docker.

```bash
# 1. Start PostgreSQL (host port 5433)
docker compose up -d db

# 2. Run the service on http://localhost:8081 (the dev profile supplies a development JWT secret)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Outside the `dev`/`test`/`local` profiles you must provide a real `JWT_SECRET`, `OTP_SECRET`, `BREVO_API_KEY` and
`BREVO_SENDER_EMAIL`, or the service refuses to start.

With the `dev` profile and no `BREVO_API_KEY`, the verification and login codes are **printed to the console**
(a `[DEV ONLY] ... code for ...` warning line) instead of being emailed. Set `BREVO_API_KEY` and `BREVO_SENDER_EMAIL`
to receive real emails locally.

Or run everything in containers:

```bash
docker compose up --build
```

Tests use the `test` profile with an in-memory H2 database, so they do **not** need Docker:

```bash
./mvnw verify
```

Swagger UI: http://localhost:8081/swagger-ui.html · OpenAPI document: http://localhost:8081/v3/api-docs

### Configuration

| Variable | Default | Description |
|---|---|---|
| `SERVER_PORT` | `8081` | HTTP port |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5433/driver_management_db` | JDBC URL |
| `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | `shareway` / `shareway` | Database credentials |
| `JWT_SECRET` | none (dev default only under the `dev` profile) | HMAC secret for JWTs (32+ characters). **Required in production**: outside the `dev`/`test`/`local` profiles the service refuses to start when it is missing or still the development example value. For local runs activate the `dev` profile (`--spring.profiles.active=dev`). |
| `STORAGE_PATH` | `./storage` | Directory for uploaded documents |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | empty | Administrator account created on startup when both are set |
| `OTP_SECRET` | none (dev default only under the `dev` profile) | HMAC-SHA256 key for the one-time codes. **Required in production**: at least 32 characters, not the development example and different from `JWT_SECRET`. Generate it with `openssl rand -base64 48`. Changing it invalidates the codes already sent. |
| `TWO_FACTOR_ENABLED` | `true` | `true`: a correct password answers `202` and emails a login code. `false`: `/auth/login` returns the token directly. Email verification at registration is required either way. |
| `BREVO_API_KEY` | empty | Brevo API key (`api-key` header). **Required in production**; without it only the `dev`/`test`/`local` profiles start and the codes go to the console. |
| `BREVO_SENDER_EMAIL` | empty | Sender address, **verified in Brevo**. Required when `BREVO_API_KEY` is set. |
| `BREVO_SENDER_NAME` | `ShareWay` | Sender name shown in the inbox |
| `BREVO_BASE_URL` | `https://api.brevo.com` | Brevo API base URL (only change it for tests) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200,http://localhost:5173,http://localhost:3000` | Comma-separated allowed origins |
| `AUTO_VERIFY_EMAIL` | `false` | Seeding switch. With `true`, `POST /auth/register` creates accounts already email-verified and sends no verification code; the response then carries `emailVerificationRequired=false` and no challenge fields. Flip it on only while loading demo data from a script and switch it back off afterwards. |

## API

All business endpoints live under `/api/v1`. Protected endpoints expect `Authorization: Bearer <token>`.
Every id (users, documents, vehicles, availability slots and the `driverId`/`userId` fields) is a UUID string; a path id
that is not a UUID returns `400`.

| Method | Path | Access | Description |
|---|---|---|---|
| GET | `/actuator/health` | Public | Health check |
| GET | `/v3/api-docs` | Public | OpenAPI document |
| GET | `/swagger-ui.html` | Public | Swagger UI |
| POST | `/api/v1/auth/register` | Public | Register a passenger account pending email verification and email a code (`201` with the challenge, `409` duplicate email, `503` email not sent) |
| POST | `/api/v1/auth/login` | Public | Log in: `202` with a `LOGIN_2FA` challenge, or `200` `{accessToken, tokenType, expiresIn}` when `TWO_FACTOR_ENABLED=false` (`401` bad credentials, `403` `EMAIL_NOT_VERIFIED`) |
| POST | `/api/v1/auth/email/verify` | Public | `{challengeId, code}`: confirm the email and get a token (`401` wrong code, `410` expired/locked/used) |
| POST | `/api/v1/auth/2fa/verify` | Public | `{challengeId, code}`: complete a two-factor login and get a token (`401`, `410`) |
| POST | `/api/v1/auth/challenges/resend` | Public | `{challengeId}`: email a new code (`202`, `410`, `429` cooldown or limit) |
| GET | `/api/v1/users/me` | Authenticated | Profile of the current user |
| PATCH | `/api/v1/users/me` | Authenticated | Edit the current user: `{fullName?, phone?}`; at least one field, email is not editable here |
| PUT | `/api/v1/users/me/password` | Authenticated | Change the password: `{currentPassword, newPassword}` → `204`; `422` `INVALID_CURRENT_PASSWORD` or `PASSWORD_UNCHANGED` (never 401, so the session stays open) |
| POST | `/api/v1/users/me/deletion` | Authenticated | Anonymize the account in place: `{password}` → `204`; `422` `INVALID_CURRENT_PASSWORD`, `403` `ADMIN_ACCOUNT` (admins cannot delete themselves from here). `POST` on a subresource because some proxies drop the body of a `DELETE`. After it, this and any other service answer `401` to a token of the account and `/drivers/{id}/public-profile` answers `404` |
| POST | `/api/v1/users/me/driver-profile` | Authenticated | Register as a driver: role becomes `DRIVER`, status `PENDING_VERIFICATION` (`409` already a driver or license taken) |
| GET | `/api/v1/users/me/driver-profile` | Authenticated | Driver profile (`404` if not a driver) |
| GET | `/api/v1/drivers/{id}/public-profile` | Authenticated | Public driver profile: `fullName`, `driverStatus`, `licenseNumber` (`404` if not a driver) |
| POST | `/api/v1/drivers/me/documents` | DRIVER | Upload a document (multipart `type` + `file`; PDF/JPEG/PNG up to 5 MB) |
| GET | `/api/v1/drivers/me/documents` | DRIVER | List my documents |
| GET | `/api/v1/drivers/me/documents/{id}` | DRIVER | One of my documents (`404` if not mine) |
| GET | `/api/v1/driver-documents` | ADMIN | List documents (optional `?status=PENDING\|APPROVED\|REJECTED`); each row carries the `driver` who submitted it |
| PATCH | `/api/v1/driver-documents/{id}/review` | ADMIN | `{decision: APPROVED\|REJECTED, reason}`; `reason` is required to reject |
| POST | `/api/v1/drivers/me/vehicles` | DRIVER | Register a vehicle (`409` plate taken); verification is not required |
| GET | `/api/v1/drivers/me/vehicles` | DRIVER | List my vehicles |
| GET | `/api/v1/drivers/me/vehicles/{id}` | DRIVER | One of my vehicles (`404` if not mine) |
| PUT | `/api/v1/drivers/me/vehicles/{id}` | DRIVER | Update one of my vehicles (`404` if not mine, `409` plate taken) |
| GET | `/api/v1/drivers/{id}/vehicle` | ADMIN | Current vehicle of a driver (`404` if the driver has none) |
| PUT | `/api/v1/drivers/me/availability` | DRIVER | Replace my weekly availability |
| GET | `/api/v1/drivers/me/availability` | DRIVER | My weekly availability, ordered by day and start time |

### Email verification and two-factor login

```
REGISTER: POST /auth/register  -> 201 {..., emailVerificationRequired: true, challengeId, maskedEmail, expiresIn: 600, resendAvailableIn: 60}
          POST /auth/email/verify {challengeId, code} -> 200 {accessToken, tokenType, expiresIn}
LOGIN:    POST /auth/login     -> 202 {twoFactorRequired: true, purpose: "LOGIN_2FA", challengeId, maskedEmail, expiresIn: 300, resendAvailableIn: 60}
          POST /auth/2fa/verify {challengeId, code}   -> 200 {accessToken, tokenType, expiresIn}
          (email not verified yet -> 403 {code: "EMAIL_NOT_VERIFIED", challengeId, purpose: "EMAIL_VERIFICATION", maskedEmail, expiresIn, resendAvailableIn}
           and a new verification code is emailed; confirm it with /auth/email/verify)
RESEND:   POST /auth/challenges/resend {challengeId} -> 202 {expiresIn, resendAvailableIn, remainingResends}
```

Rules:

- Codes have 6 digits from `SecureRandom` and are single use. They expire after **10 minutes** (`EMAIL_VERIFICATION`)
  or **5 minutes** (`LOGIN_2FA`).
- Only `HMAC-SHA256(OTP_SECRET, challengeId + ":" + code)` is stored (table `verification_challenges`), and codes are
  compared with `MessageDigest.isEqual` (constant time). The code never appears in production logs; the console
  sender that prints it only exists under the `dev`/`test`/`local` profiles.
- **5 wrong codes** lock the challenge: the fifth answers `401` with `remainingAttempts: 0`, after that `410 CHALLENGE_LOCKED`.
- **Resend**: 60 s cooldown, at most 3 resends per challenge. Each resend replaces the previous code and restarts its
  validity, so it also works after the code expired.
- Opening a new challenge (a new login, or a new verification code at login) invalidates the open challenge of the same
  user and purpose.
- `TWO_FACTOR_ENABLED=false` returns the token straight from `/auth/login`, so the web, mobile and admin clients keep
  working while they are updated. Email verification at registration is always on.
- The `users.email_verified` column is created with `DEFAULT true`, so **every account that existed before this change
  is verified**. New passengers start unverified; the administrator created from `ADMIN_EMAIL` starts verified.
  Accounts with a fake email cannot pass two-factor login and must be recreated with a real one.
- If the email cannot be sent the request fails with `503 EMAIL_DELIVERY_FAILED` and nothing is saved (at registration
  the account is not created, so the user can retry).
- Brevo: `POST https://api.brevo.com/v3/smtp/email` with the `api-key` header. Two Spanish HTML templates with the
  ShareWay colors (`#0F5F73`, `#F2A31B`): "Confirma tu correo" and "Tu código para iniciar sesión". The sender must be
  verified in Brevo and the first emails may land in spam. For test accounts, Gmail aliases such as
  `you+passenger1@gmail.com` are different ShareWay accounts whose codes all reach the same inbox.

Verification error codes (`code` field of the error body):

| Status | `code` | Meaning |
|---|---|---|
| 401 | `INVALID_CODE` | Wrong code; `remainingAttempts` says how many are left |
| 403 | `EMAIL_NOT_VERIFIED` | Login with a correct password on an unverified account; carries the new challenge |
| 410 | `CODE_EXPIRED` | The code expired; request a new one with `/auth/challenges/resend` |
| 410 | `CHALLENGE_LOCKED` | 5 wrong codes; log in (or register) again |
| 410 | `CHALLENGE_UNAVAILABLE` | Unknown, already used, replaced, or sent to the wrong endpoint |
| 429 | `RESEND_COOLDOWN` | Too soon; `resendAvailableIn` and the `Retry-After` header give the seconds to wait |
| 429 | `RESEND_LIMIT_REACHED` | 3 resends already used; log in (or register) again |
| 503 | `EMAIL_DELIVERY_FAILED` | Brevo rejected the message or did not answer |

Decisions taken while implementing (plan section 4.2):

- The account state is the boolean `emailVerified` (`false` = the plan's `PENDING_EMAIL`, `true` = `ACTIVE`); there is no
  separate status column.
- The register response keeps the previous user fields (`id`, `email`, `fullName`, ...) and adds the challenge fields, so
  existing clients do not break. `userId` repeats `id`.
- The challenge id is part of the HMAC input, so the same code hashes differently in every challenge.
- Failed attempts are kept across resends, so resending never grants more than 5 guesses per challenge.
- A code that does not have 6 digits answers `400` and does not use an attempt.
- The challenge row is locked (`SELECT ... FOR UPDATE`) while a code is checked, so parallel guesses cannot exceed the limit.
- Per-IP rate limiting of `/auth/*` belongs to the API gateway (plan 4.3, item 2); this service limits attempts per challenge.
- `TWO_FACTOR_ENABLED` defaults to `true` (secure by default); set it to `false` explicitly while the clients catch up.
- Old challenges are not purged yet; they are small and can be deleted later by `created_at`.

### Driver verification

Document types: `DRIVERS_LICENSE`, `NATIONAL_ID`, `CRIMINAL_RECORD`, `VEHICLE_REGISTRATION`; statuses: `PENDING`, `APPROVED`, `REJECTED`.
A file is accepted only if its declared content type is PDF, JPEG or PNG **and** its first bytes match that format.
Files are stored under `STORAGE_PATH` with a random UUID name.

When `DRIVERS_LICENSE`, `NATIONAL_ID` and `CRIMINAL_RECORD` are all approved, the driver becomes `VERIFIED` and a `DriverVerified`
domain event is published. Rejecting a document publishes `DocumentRejected`. A document can be reviewed only once (`409` otherwise);
the driver uploads a new one instead. Events are published through Spring application events and, for now, only logged.

### Vehicles

Body: `{plate, brand, model, year, color, seats}`. The plate has 6 letters or digits with an optional hyphen and is stored
in the canonical form `ABC-123` (so `abc123` and `ABC-123` are the same plate). `year` goes from 2000 to next year and `seats` from 1 to 8.

### Availability

`PUT` replaces the whole weekly schedule (an empty list clears it):

```json
{ "slots": [ { "dayOfWeek": "MONDAY", "startTime": "07:00", "endTime": "09:00" } ] }
```

Times use `HH:mm`. Each slot needs `startTime` before `endTime`, and slots on the same day must not overlap
(adjacent slots such as 07:00-09:00 and 09:00-11:00 are fine). Violations return `400`.

### Administrators

There is no public endpoint to create administrators. Set `ADMIN_EMAIL` and `ADMIN_PASSWORD` to create one on startup
(nothing is created when they are empty).

### Authentication

Tokens are stateless JWTs (HS256) valid for 60 minutes. Claims: `sub` and `userId` are the user UUID, `email` the user
email and `role` the role at login time. The API gateway and the other services validate them with the same `JWT_SECRET`.
The filter reloads the user from the database on every request, so a role change (for example PASSENGER to DRIVER)
applies immediately without logging in again.

Ids used to be numeric. Hibernate (`ddl-auto=update`) cannot turn the old `bigint` id columns into `uuid`, so a database
created before the change must be recreated (for example `docker compose down -v`).
Passwords are stored with BCrypt and must have 8 to 72 characters with at least one letter and one number.

### Error format

Every error uses the same body:

```json
{
  "timestamp": "2026-10-03T07:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/auth/register",
  "fieldErrors": [{ "field": "email", "message": "must be a well-formed email address" }]
}
```

| Status | When |
|---|---|
| 400 | Invalid input (Bean Validation or domain rule) |
| 401 | Missing, invalid or expired token; bad credentials |
| 403 | Authenticated but the role is not allowed |
| 404 | Resource not found or not owned by the caller |
| 409 | Duplicate data or conflicting state |
| 410 | Verification challenge expired, locked or no longer valid |
| 429 | Code resend too soon or over the limit |
| 503 | The verification email could not be sent |

The verification endpoints add a `code` field (and `remainingAttempts` or the challenge when it applies); see
[Email verification and two-factor login](#email-verification-and-two-factor-login).

## Git workflow (GitFlow)

- `main`: base project only.
- `develop`: integration branch.
- `feature/<name>`: created from an up-to-date `develop`, merged back with `git merge --no-ff`, never deleted.
- `fix/<name>`: corrections after integration, same flow as features.

Feature branches, in order: `feature/project-setup`, `feature/user-auth`, `feature/us16-driver-registration`,
`feature/us17-document-upload`, `feature/us18-vehicle-registration`, `feature/us19-driver-availability`,
`feature/us-xx-email-verification-2fa`.

Every branch must pass `mvn -B clean verify` before it is merged. CI runs the same command on pushes and pull requests to `main` and `develop`.

## Commit convention

[Conventional Commits](https://www.conventionalcommits.org/) in English: `type(scope): description`, imperative mood, subject of 72 characters or less.
Types: `feat`, `fix`, `test`, `docs`, `chore`, `ci`, `build`, `refactor`.
