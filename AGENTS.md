Quick notes for agents (only repository‑specific facts an agent would likely miss)

- Language / build
  - Java 11 (pom.xml maven.compiler.source/target = 11). Use Maven commands (mvn).
  - Primary artifact: shaded fat JAR produced by mvn package -> target/bookstore-java-0.1.0-SNAPSHOT.jar (maven-shade-plugin, mainClass=com.bookstore.BookstoreApp).

- How to run the app (recommended)
  - The easiest reproducible way is docker-compose up (root docker-compose.yml). This starts both the API and a MongoDB service and runs the mongo-init script.
  - docker-compose maps port 8080 on the host -> container. The API base URL is hardcoded to http://0.0.0.0:8080/api/ in code.

- How to run locally without Docker
  - Build: mvn package
  - Run: java -jar target/bookstore-java-0.1.0-SNAPSHOT.jar
  - Important: BookService hardcodes the MongoDB URI to mongodb://mongodb:27017 (host name "mongodb"). Running the jar locally requires either:
    - running a MongoDB container on the same Docker network and using the host name "mongodb", or
    - changing BookService.mongoUri (or setting up hostname mapping) — prefer running docker-compose instead.

- Tests
  - Unit tests: mvn test (JUnit 5 + Mockito). Current tests mock BookService and do NOT require MongoDB.
  - The project has no integration test harness that depends on Docker; if you add integration tests that use real MongoDB, run docker-compose up first.

- API surface (what to call)
  - Base path: /api
  - Endpoints (controller: /books):
    - GET /api/books/health -> 200 OK (health check)
    - GET /api/books?category=<name> -> list filtered by category name
    - GET /api/books/single?id=<id> OR ?name=<title> -> returns a single book
      - NOTE: passing ?author=... will throw a RuntimeException (not implemented) — avoid using author query param.
    - POST /api/books -> CreateBookDTO JSON in body. Required: title. Fields present in CreateBookDTO: title, author, categoryId (string name), quantity (int), description, language, active (bool), inactiveDate (date), publisher, publisherDate (date).
    - PUT /api/books -> UpdateBookDTO JSON in body. UpdateBookDTO fields: Id (string), quantity (int), active (bool). Controller expects Id present to upsert; otherwise returns 404.

- Data initialization / Mongo quirks
  - docker-compose mounts ./mongo-init/01-init-bookstore.js into the container. That script creates a categories collection and inserts static categories.
  - Because docker-compose uses a named volume (mongodb-data), the init script runs only on the first startup of the volume. To re-run the init script remove the volume (docker-compose down -v) or delete the named volume.
  - The code stores books in a "books" collection and expects categories as static data in code (Category.STATIC_CATEGORIES) and also ships a categories collection in the DB init script (they must match).

- Known code pitfalls that trip automation
  - BookService.getBook compares String ids with == (line uses b.getId() == Id). That's a Java bug (use equals). Tests do not cover id lookup; be conservative when changing logic and add unit tests first.
  - BookController throws an unchecked RuntimeException when author filter is provided on /single. Do not call /single with author in automated checks.
  - Main class (BookstoreApp) hardcodes base URI and has no graceful shutdown handling — long‑running processes will just print startup and keep running.

- Opencode / model config (repository tooling)
  - README instructs configuring opencode with Azure Cognitive Services models (opencode auth login and opencode models refresh). See .opencode/opencode.jsonc for provider settings and instructions paths. Agents that execute plan/build steps may need opencode credentials configured.

- Useful commands summary (copy/paste safe)
  - Start full system (recommended): docker-compose up
  - Build locally: mvn package
  - Run locally (after build + ensure Mongo reachable at host "mongodb"): java -jar target/bookstore-java-0.1.0-SNAPSHOT.jar
  - Run tests: mvn test
  - Clean everything (remove mongo volume to re-run init script): docker-compose down -v

- Where to look first in this repo
  - pom.xml (build and dependency versions)
  - Dockerfile / docker-compose.yml (how the app and Mongo are wired)
  - src/main/java/com/bookstore/BookstoreApp.java (main entrypoint and base URL)
  - src/main/java/com/bookstore/service/BookService.java (Mongo usage and hardcoded uri)
  - src/main/java/com/bookstore/controller/BookController.java (endpoints and DTO expectations)

Keep changes small and test-driven: add a unit test before fixing behavioural bugs (id equality, author filter) because current tests are sparse.
