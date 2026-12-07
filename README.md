# Hotel Management API

REST backend for a hotel: rooms, guests, reservations, housekeeping and billing.
Spring Boot 3.5 on Java 17, MySQL 8, Flyway, JWT security.

## Run it

1. **PostgreSQL** — create the database (Flyway builds the schema on start-up):

   ```sql
   CREATE USER hotel WITH PASSWORD 'hotel';
   CREATE DATABASE hotel_management OWNER hotel;
   ```

2. **Start the app**

   ```bash
   mvn spring-boot:run
   ```

   On the `dev` profile it seeds an admin user and 19 demo rooms.

3. **Sign in and call the API**

   ```bash
   curl -X POST http://localhost:8080/api/v1/auth/login \
        -H 'Content-Type: application/json' \
        -d '{"email":"admin@hotel.local","password":"Admin@12345"}'
   ```

   Use the returned `accessToken` as `Authorization: Bearer <token>`.
   Swagger UI: <http://localhost:8080/swagger-ui.html>

## Configuration

Everything is set in `application.yml` and overridable by environment variable:

| Variable | Default | Notes |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/hotel_management?...` | |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / empty | set these for your MySQL account |
| `JWT_SECRET` | dev value | **must be set in production**, 32+ bytes |
| `SPRING_PROFILES_ACTIVE` | `dev` | `prod` turns off seeding and SQL logs |
| `SERVER_PORT` | `8080` | |

`app.booking.*` holds the business limits (max nights, how far ahead you can book, hold minutes, tax rate, currency).

## Endpoints

| Method | Path | Who |
|---|---|---|
| POST | `/api/v1/auth/login` | anyone |
| GET | `/api/v1/rooms` (filters: `type`, `status`, `floor`, paged) | any signed-in user |
| POST/PUT/DELETE | `/api/v1/rooms`, `/api/v1/rooms/{id}` | ADMIN, MANAGER |
| PATCH | `/api/v1/rooms/{id}/status` | ADMIN, MANAGER, RECEPTIONIST, HOUSEKEEPING |
| GET/POST/PUT/DELETE | `/api/v1/guests` | ADMIN, MANAGER, RECEPTIONIST |
| GET | `/api/v1/reservations/availability?checkIn=&checkOut=&type=&guests=` | any signed-in user |
| POST | `/api/v1/reservations` | ADMIN, MANAGER, RECEPTIONIST |
| POST | `/api/v1/reservations/{id}/confirm` `/check-in` `/check-out` `/cancel` | ADMIN, MANAGER, RECEPTIONIST |
| GET/POST/PATCH | `/api/v1/housekeeping/tasks...` | ADMIN, MANAGER, HOUSEKEEPING |
| GET/POST | `/api/v1/invoices`, `/api/v1/invoices/{id}/payments` | ADMIN, MANAGER, RECEPTIONIST |
| GET | `/api/v1/dashboard/occupancy` | ADMIN, MANAGER, RECEPTIONIST |

Errors are RFC 9457 `application/problem+json`. Validation failures list every field under `violations`.

## How it is built (and why)

- **Layers**: `controller` (HTTP only) → `service` (rules, transactions) → `repository` (Spring Data) → entity.
  DTOs are records; entities never leave the service, so JSON shape and lazy loading cannot surprise you.
- **Package by feature** (`room`, `guest`, `reservation`, ...) rather than by technical layer: a change to
  booking touches one folder.
- **Double booking** is prevented by a half-open date range (`[checkIn, checkOut)`), a row lock on the room
  (`SELECT ... FOR UPDATE`) around the overlap check, and a query that only counts *blocking* statuses.
- **Money** is `BigDecimal` with an explicit currency; tax is computed once and stored with the reservation.
- **Audit**: `created_at/by`, `updated_at/by` and `version` (optimistic lock) on every entity, filled by JPA auditing.
- **Deletes** of rooms and guests are soft (`@SQLDelete` + `@SQLRestriction`) so history stays readable.
- **Time** comes from an injected `Clock`, so pricing and check-in rules are unit-testable.
- **Security**: stateless JWT, BCrypt passwords, `@PreAuthorize` on services (not just URLs), JSON 401/403,
  CSP and frame-deny headers, no secrets or stack traces in responses.
- **Schema** is owned by Flyway (`ddl-auto: validate`), with CHECK constraints mirroring the enums.
- **MySQL specifics**: InnoDB + `utf8mb4`, `DECIMAL(12,2)` for money, `DATETIME(6)` written in UTC, and
  the transaction isolation set to `READ_COMMITTED` — MySQL's default `REPEATABLE READ` would let the
  double-booking check read stale rows under concurrency.
- **Seeding** only on the `dev` profile; the bootstrap admin is disabled on `prod`.

## Tests

```bash
mvn test                                   # unit tests (no Docker needed)
mvn test -Dtest=ReservationApiTest         # needs Docker running (Testcontainers + MySQL)
```

- `ReservationTest`, `InvoiceTest`, `RoomTest` — domain rules, no Spring.
- `ReservationServiceTest` — service rules with mocked repositories and a fixed clock.
- `ReservationApiTest` — end-to-end through MockMvc against real PostgreSQL and Flyway migrations.

## Next steps that are deliberately not done

- Refresh tokens / token revocation (currently an 8-hour access token and no logout).
- Housekeeping task auto-creation after check-out.
- Reports (revenue, ADR, RevPAR) and CSV/PDF export of invoices.
- ShedLock if you run more than one instance with the expiry job.
