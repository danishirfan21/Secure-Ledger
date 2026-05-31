# SecureLedger API

SecureLedger API is a backend-only Spring Boot portfolio project that demonstrates enterprise Java backend fundamentals through a secure wallet/ledger system.

## Current milestone: Milestone 6 — Docker Compose

This milestone adds a complete local Docker Compose setup for the application and its infrastructure dependencies.

### Included so far

- Java 17
- Spring Boot
- Spring Web
- Spring Data JPA
- Spring Security
- JWT issuing and validation
- MySQL-ready production configuration
- H2 test configuration
- Liquibase migrations
- Bean validation
- Wallet creation and lookup APIs
- Protected wallet and transfer endpoints
- Transactional transfer API
- Ledger entries for debit and credit records
- `@Version` optimistic locking support on wallets
- Redis-ready wallet lookup caching
- Cache update on wallet creation
- Cache eviction after transfers
- RabbitMQ-ready `TransferCompletedEvent` publishing
- RabbitMQ consumer for transfer notification/audit handling
- Docker Compose for app, MySQL, Redis, and RabbitMQ
- Automated MockMvc, cache, publisher, and consumer tests

### Not included yet

The following are intentionally not added yet:

- CI/CD
- Frontend
- Real email/SMS notification delivery
- Production-grade user registration

## Demo credentials

Authentication uses a simple in-memory demo user for now.

```text
username: demo-user
password: demo-password
```

The JWT secret in `application.yml` and `docker-compose.yml` is for local development only. Replace it before using this project outside a portfolio/demo environment.

## Run with Docker Compose

From the project root:

```bash
docker compose up --build
```

This starts:

| Service | Port | Purpose |
|---|---:|---|
| App | `8080` | SecureLedger API |
| MySQL | `3306` | Main database |
| Redis | `6379` | Wallet lookup cache |
| RabbitMQ | `5672` | Transfer event broker |
| RabbitMQ Management UI | `15672` | Broker dashboard |

RabbitMQ Management UI credentials:

```text
username: secureledger
password: secureledger
```

Stop the stack:

```bash
docker compose down
```

Stop the stack and remove the MySQL volume:

```bash
docker compose down -v
```

## Run tests

Tests use H2 and simple in-memory cache, so MySQL, Redis, and RabbitMQ are not required for automated tests.

```bash
mvn test
```

## Run locally without Docker Compose

Make sure MySQL, Redis, and RabbitMQ are running locally and match `application.yml`, then run:

```bash
mvn spring-boot:run
```

Default local infrastructure settings:

```text
MySQL database: secureledger
MySQL username: secureledger
MySQL password: secureledger
Redis host: localhost
Redis port: 6379
RabbitMQ host: localhost
RabbitMQ port: 5672
RabbitMQ username: guest
RabbitMQ password: guest
```

## API endpoints

### Login

```http
POST /auth/login
Content-Type: application/json
```

Request:

```json
{
  "username": "demo-user",
  "password": "demo-password"
}
```

Response:

```json
{
  "tokenType": "Bearer",
  "accessToken": "<jwt>",
  "expiresInSeconds": 3600
}
```

### Create wallet

Requires JWT authentication.

```http
POST /wallets
Authorization: Bearer <jwt>
Content-Type: application/json
```

Request:

```json
{
  "ownerName": "Danish",
  "initialBalance": 1000
}
```

Behavior:

- creates the wallet
- returns `201 Created`
- stores the wallet response in the `wallets` cache

### Fetch wallet

Requires JWT authentication.

```http
GET /wallets/{id}
Authorization: Bearer <jwt>
```

Behavior:

- returns wallet details
- caches successful wallet lookup in the `wallets` cache
- returns `404 Not Found` when the wallet does not exist

### Transfer money

Requires JWT authentication.

```http
POST /transfers
Authorization: Bearer <jwt>
Content-Type: application/json
```

Request:

```json
{
  "sourceWalletId": 1,
  "destinationWalletId": 2,
  "amount": 150
}
```

Behavior:

- debits the source wallet
- credits the destination wallet
- creates one debit ledger entry and one credit ledger entry
- runs inside a single `@Transactional` boundary
- evicts source and destination wallet cache entries after transfer
- publishes a `TransferCompletedEvent`
- rejects insufficient funds with `400 Bad Request`
- returns `404 Not Found` if either wallet is missing

## Example curl flow

Login and store the token:

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"demo-user","password":"demo-password"}' \
  | sed -E 's/.*"accessToken":"([^"]+)".*/\1/')
```

Create two wallets:

```bash
curl -i -X POST http://localhost:8080/wallets \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"ownerName":"Danish","initialBalance":1000}'

curl -i -X POST http://localhost:8080/wallets \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"ownerName":"Ayesha","initialBalance":250}'
```

Transfer money:

```bash
curl -i -X POST http://localhost:8080/transfers \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"sourceWalletId":1,"destinationWalletId":2,"amount":150}'
```

Fetch a wallet:

```bash
curl -i http://localhost:8080/wallets/1 \
  -H "Authorization: Bearer $TOKEN"
```

## Database

Production configuration is MySQL-ready and can be overridden through environment variables:

```yaml
spring:
  datasource:
    url: ${SPRING_DATASOURCE_URL}
    username: ${SPRING_DATASOURCE_USERNAME}
    password: ${SPRING_DATASOURCE_PASSWORD}
```

Tests use H2 in MySQL compatibility mode.

## Caching

Production configuration uses Redis through Spring Cache:

```yaml
spring:
  cache:
    type: redis
  data:
    redis:
      host: ${SPRING_DATA_REDIS_HOST:localhost}
      port: ${SPRING_DATA_REDIS_PORT:6379}
```

The current cache name is:

```text
wallets
```

Test configuration uses Spring's simple in-memory cache to avoid requiring Redis during automated tests.

## Messaging

RabbitMQ messaging is enabled by default in `application.yml`:

```yaml
app:
  messaging:
    rabbitmq:
      enabled: true
```

Current messaging constants:

```text
exchange: secureledger.transfer.exchange
queue: secureledger.transfer.completed.queue
routing key: transfer.completed
```

On successful transfer, the application publishes:

```json
{
  "transferId": "uuid",
  "sourceWalletId": 1,
  "destinationWalletId": 2,
  "amount": 150
}
```

The consumer currently delegates to `TransferNotificationHandler`, which logs the handled event. This keeps the milestone focused while leaving room for real notification/audit persistence later.

Tests disable RabbitMQ with:

```yaml
app:
  messaging:
    rabbitmq:
      enabled: false
```

This avoids requiring a live broker during automated tests.

## Liquibase

Schema changes are managed through Liquibase:

```text
src/main/resources/db/changelog/db.changelog-master.xml
src/main/resources/db/changelog/001-create-wallets-table.xml
src/main/resources/db/changelog/002-create-ledger-entries-table.xml
```

## Docker files

```text
Dockerfile
.dockerignore
docker-compose.yml
```

The Dockerfile builds the Spring Boot jar using Maven and runs it on a Java 17 JRE image.

## Milestone status

Milestone 6 completes the planned foundation:

- secure wallet APIs
- transactional transfers
- ledger persistence
- Redis caching
- RabbitMQ event flow
- Dockerized local infrastructure

The project is now ready for polish work such as CI/CD, richer tests, API documentation, or production hardening.
