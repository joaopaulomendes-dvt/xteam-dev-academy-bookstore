# Bookstore API

A RESTful book inventory management API built with Java 21 and MongoDB
(Jersey/Grizzly, JAX-RS). Supports creating, updating, retrieving, and listing books,
plus author management (FEAT-010).

## Prerequisites

- Java 21 (LTS)
- Maven 3.9+
- Docker & Docker Compose

## Getting Started

```bash
docker-compose up -d
curl http://localhost:8080/api/books/health
```

The API is served at `http://localhost:8080/api`.

### Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `MONGO_URI` | `mongodb://mongodb:27017` | MongoDB connection URI |

## API Documentation

| Resource | URL |
|----------|-----|
| OpenAPI spec | [`docs/openapi.yaml`](docs/openapi.yaml) |
| Functional docs | [`docs/FUNCTIONAL.md`](docs/FUNCTIONAL.md) |
| Technical docs | [`docs/TECHNICAL.md`](docs/TECHNICAL.md) |
| Changelog (M2) | [`docs/CHANGELOG-milestone-2.md`](docs/CHANGELOG-milestone-2.md) |
| Release (M3/FEAT-010) | [`docs/CHANGELOG-feat-010.md`](docs/CHANGELOG-feat-010.md) |

## Endpoints

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/books/health` | Health check |
| `GET` | `/api/books?category=&authorId=` | List books (unknown category → empty list) |
| `GET` | `/api/books/single?id=&name=&author=` | Get a book by id, exact title or author id |
| `POST` | `/api/books` | Create a book (`title` required, optional `authorId`) |
| `PUT` | `/api/books` | Partial update (`id` + at least one of `quantity`/`active`) |
| `POST` | `/api/authors` | Create an author (`name` required, max 255) |
| `GET` | `/api/authors` | List active authors (soft-deleted excluded) |
| `GET` | `/api/authors/{id}` | Get an author |
| `DELETE` | `/api/authors/{id}` | Soft-delete an author |
| `GET` | `/api/openapi.yaml` | Served OpenAPI specification |
| `GET` | `/api/swagger-ui` | Swagger UI |

## Testing

```bash
mvn verify                                  # unit tests + JaCoCo coverage gate (≥70% line)
BOOKSTORE_IT=1 mvn test -Dtest=BookstoreIT # integration tests (Testcontainers, needs Docker)
```

## Architecture

Java 21 · Jersey 3.1 (JAX-RS) on embedded Grizzly · MongoDB (sync driver) ·
Maven fat JAR (`maven-shade-plugin`) · JUnit 5 + Mockito · JaCoCo.
Details in [`docs/TECHNICAL.md`](docs/TECHNICAL.md).

## Maintainers

Bookstore Engineering — open a GitHub issue in this repository.

-----

# Configure your setup

Before you start it is necessary to configure your models with the Hackathon API Key.
To do that open opencode and execute ```/connect``` command and choose Azure Cognitive Services. It will ask you for your API Key to enable models GPT-5-mini and GPT-5.1-codex-mini. Those are the models that will be used on this challenge.

Alternatively you can set outside the Terminal UI using_

```bash
opencode auth login --provider azure-cognitive-services
opencode models azure-cognitive-services --refresh
```

You will have to configure the resource name provided on your local project file `.opencode/opencode.jsonc` for the azure-cognitive-services provider. The resource name is the name of your Azure Cognitive Services resource.

-----

To configure GitHub MCP create a GitHub PAT (Personal Access Token) and add set it on  your local project  file `.opencode/opencode.jsonc`:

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
