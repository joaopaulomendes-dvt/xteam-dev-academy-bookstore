# Bookstore API

## Project Title & Description
Bookstore API is a lightweight Jakarta JAX-RS service that manages bookstore inventory (books and categories) and persists data in MongoDB.

## Prerequisites
- Java 21 (LTS) installed locally
- Maven 3.9+
- Docker & Docker Compose for running the MongoDB service
- Environment variable `MONGODB_URI` (defaults to `mongodb://mongodb:27017` when running inside Docker)

## Getting Started
1. Build the shaded jar:
   ```bash
   mvn clean package
   ```
2. Run the service locally:
   ```bash
   java -jar target/bookstore-java-0.1.0-SNAPSHOT.jar
   ```
   Ensure MongoDB is available at the host configured via `MONGODB_URI`.
3. Or start the full stack (API + MongoDB):
   ```bash
   docker-compose up
   ```

## API Documentation Link
- OpenAPI spec: `docs/openapi.yaml`
- Markdown version of the spec: `docs/openapi.md`

## Testing Setup
- Unit tests: `mvn test`
- Integration tests: Not included yet; consider adding Testcontainers-based suites later when we tackle technical debt.

## Architecture/Design Notes
- Entry point: `BookstoreApp` (Grizzly server, Jersey ResourceConfig, JSON-B).
- Controllers: `BookController` exposes `/api/books` endpoints using kebab-case paths.
- Service layer: `BookService` orchestrates business logic and MongoDB access via a shared `MongoConnection`.
- Persistence: MongoDB database `bookstore`, collection `books`, categories seeded by `mongo-init/01-init-bookstore.js`.
- Error handling: RFC 7807 Problem Details responses are emitted by exception mappers and include trace IDs from `TraceIdFilter`.
- Logging: JSON-formatted stdout logs (Logback + Logstash) and trace IDs for observability.

## Maintainers
- Primary maintainers: your team (insert actual Slack channel or email as needed)
- For urgent issues contact the code owners or open a ticket via the shared board.
