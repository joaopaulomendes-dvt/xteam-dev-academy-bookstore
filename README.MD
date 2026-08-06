# Bookstore API

Java 21, MongoDB, and Jersey compose the Bookstore inventory API. It manages book lifecycle (create, list, get, discontinue) and now aligns with `COMPANY_GUIDELINES.md` for logging, error handling, testing, and architecture.

## Prerequisites

- Java 21 (SDK). The Maven build compiles with Java 21 (`maven.compiler.source/target` set to 21).
- Docker & Docker Compose (for running MongoDB and the app locally).
- The Hackathon OpenCode CLI configured for Azure Cognitive Services (see below).

## Getting started

1. Start MongoDB + the API via Docker Compose:
   ```bash
   docker-compose up --build
   ```
2. Alternatively, run the Maven build locally (expects Java 21):
   ```bash
   mvn -DskipTests=false verify
   ```

The test phase runs unit and integration suites and enforces JaCoCo coverage (≥70% line coverage).

## API documentation

- The OpenAPI 3.0 contract lives at [`openapi.yaml`](./openapi.yaml).
- Error responses conform to RFC 7807 (`ProblemDetail`), and JSON logging includes a `traceId` header emitted via `TraceIdFilter`.

## Testing setup

- Unit tests use JUnit 5, Mockito, and a lightweight Mockito-based Mongo stub (`BookServiceTest`).
- Integration tests boot a Jersey test server + Testcontainers-managed MongoDB (`BookstoreIntegrationTest`).
- Coverage is measured by JaCoCo, and builds fail if line coverage falls below 70% (`jacoco:check`).

## Architecture notes

- `BookstoreConfig` centralizes Mongo connection metadata and environment overrides.
- `MongoClientProvider` manages a singleton `MongoClient` and closes it via the JVM shutdown hook.
- `ProblemDetailsMapper` returns RFC 7807 responses for validation, not found, and unexpected errors.
- Logging outputs JSON via Logback, and each request carries a `traceId` header.

## Configure your setup

Before you start it is necessary to configure your models with the Hackathon API Key.
To do that open opencode and execute `/connect` command and choose Azure Cognitive Services. It will ask you for your API Key to enable models GPT-5-mini and GPT-5.1-codex-mini. Those are the models that will be used on this challenge.

Alternatively you can set outside the Terminal UI using:

```bash
opencode auth login --provider azure-cognitive-services
opencode models azure-cognitive-services --refresh
```

You will have to configure the resource name provided on your local project file `.opencode/opencode.jsonc` for the azure-cognitive-services provider. The resource name is the name of your Azure Cognitive Services resource.

----

To configure GitHub MCP create a GitHub PAT (Personal Access Token) and add set it on your local project file `.opencode/opencode.jsonc`:

```jsonc
{
  "mcp": {
    "github": {
      "type": "remote",
      "url": "https://api.githubcopilot.com/mcp/",
      "enabled": true,
      "token": "Bearer <YOUR_PERSONAL_ACCESS_TOKEN>"
    }
  }
}
```
