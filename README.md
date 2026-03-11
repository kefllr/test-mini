# Mini Test: Two Spring Boot Apps with Postgres and Docker

- **Service A (api-auth):** auth, JWT, Postgres, protected `/api/process` that calls Service B and saves a log.
- **Service B (api-data):** `/api/transform` with `X-Internal-Token` validation.
- **Postgres:** users and `processing_log` (JPA `ddl-auto=update`).

## Run

### 1) Build

```bash
mvn -f api-auth/pom.xml clean package -DskipTests
mvn -f api-data/pom.xml clean package -DskipTests
docker compose up -d --build
```

Or from repo root (builds both modules):

```bash
mvn clean package -DskipTests
docker compose up -d --build
```

### 2) Register & Login

```bash
curl -X POST http://localhost:8080/api/auth/register -H "Content-Type: application/json" -d "{\"email\":\"a@a.com\",\"password\":\"pass\"}"
curl -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d "{\"email\":\"a@a.com\",\"password\":\"pass\"}"
```

Save the `token` from the login response.

### 3) Process (protected)

```bash
curl -X POST http://localhost:8080/api/process -H "Authorization: Bearer <token>" -H "Content-Type: application/json" -d "{\"text\":\"hello\"}"
```

Expected: `{ "result": "transformed text" }` and a row in `processing_log`.

### 4) Service B rejects invalid token (optional check)

```bash
# No token → 403
curl -X POST http://localhost:8081/api/transform -H "Content-Type: application/json" -d "{\"text\":\"hi\"}"

# With valid token → 200
curl -X POST http://localhost:8081/api/transform -H "X-Internal-Token: internal-secret" -H "Content-Type: application/json" -d "{\"text\":\"hi\"}"
```

## Env (docker-compose)

- **Postgres:** `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_DB`
- **api-auth:** `POSTGRES_URL`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `JWT_SECRET`, `INTERNAL_TOKEN`
- **api-data:** `INTERNAL_TOKEN`

## Acceptance (ТЗ)

- [x] Register, login, `/api/process` work via localhost with `docker compose up`.
- [x] Service B returns 403 without valid `X-Internal-Token`.
- [x] Service A stores processing logs in Postgres.
- [x] README with run and test commands.
