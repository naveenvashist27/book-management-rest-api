# Library Management REST API

[![CI](https://github.com/naveenvashist27/book-management-rest-api/actions/workflows/ci.yml/badge.svg)](https://github.com/naveenvashist27/book-management-rest-api/actions/workflows/ci.yml)

A production-style REST API for a library catalogue, built with Spring Boot 3 and Java 17. It manages books and authors on PostgreSQL. Reads are public and writes require a role. The API supports pagination, sorting and search, returns the same JSON error shape everywhere, and is documented with OpenAPI. It runs with one `docker compose up`.

## The problem

Most tutorial CRUD APIs stop at "it returns JSON". A service that other teams depend on also needs input
validation, a consistent error shape, paging for large lists, role-based write access, versioned schema
migrations and tests that keep coverage from slipping. This project builds a library catalogue API with
all of those, so it is closer to what runs in production.

## Features

- **Books and authors** with a one-to-many relationship (an author has many books)
- **CRUD** for both resources under `/api/v1`
- **Search** books by title (contains), author name (contains) and genre (exact, case-insensitive)
- **Pagination and sorting** on every list endpoint (`page`, `size`, `sort=title,asc`). Sort keys are whitelisted.
- **Validation** of request DTOs with Bean Validation (ISBN-10/13 format, required fields, lengths, publication year)
- **Consistent JSON errors** from a global `@RestControllerAdvice`, including 401 and 403 responses
- **Security**: stateless HTTP Basic with `LIBRARIAN` and `ADMIN` roles
- **Database migrations** with Flyway. PostgreSQL is used in production and H2 for dev and tests.
- **OpenAPI 3 docs** with Swagger UI
- **Tests**: Mockito unit tests, MockMvc controller tests, a JPA repository test and an end-to-end flow test, with a JaCoCo coverage gate (80% lines)
- **Docker**: multi-stage image, plus docker-compose with PostgreSQL
- **CI**: GitHub Actions runs `mvn verify` and builds the Docker image

## Architecture

```mermaid
flowchart LR
    Client([HTTP client / Swagger UI]) --> Security[Spring Security<br/>HTTP Basic + roles]
    Security --> Controllers[REST controllers<br/>BookController, AuthorController]
    Controllers -->|DTOs + validation| Services[Service layer<br/>BookService, AuthorService]
    Controllers -. errors .-> Advice[GlobalExceptionHandler<br/>JSON ApiError]
    Services --> Repos[Spring Data JPA repositories<br/>+ Specifications]
    Repos --> DB[(PostgreSQL / H2)]
    Flyway[Flyway migrations] --> DB
```

```
src/main/java/com/api/book/bootrestbook
├── config/        OpenAPI configuration
├── controller/    REST endpoints
├── dto/           Request/response records and the page wrapper
├── exception/     Custom exceptions, ApiError, GlobalExceptionHandler
├── model/         JPA entities: Author, Book
├── repository/    Spring Data repositories and search specifications
├── security/      Security filter chain, users, JSON 401/403 handler
└── service/       Business logic and transactions
```

## Endpoints

All paths are prefixed with `/api/v1`.

| Method | Path                     | Description                                         | Access            |
|--------|--------------------------|-----------------------------------------------------|-------------------|
| GET    | `/books`                 | List and search books (`title`, `author`, `genre`, `page`, `size`, `sort`) | Public |
| GET    | `/books/{id}`            | Get a book                                          | Public            |
| POST   | `/books`                 | Create a book                                       | LIBRARIAN, ADMIN  |
| PUT    | `/books/{id}`            | Update a book                                       | LIBRARIAN, ADMIN  |
| DELETE | `/books/{id}`            | Delete a book                                       | ADMIN             |
| GET    | `/authors`               | List authors (`name` filter, paging, sorting)       | Public            |
| GET    | `/authors/{id}`          | Get an author                                       | Public            |
| GET    | `/authors/{id}/books`    | List an author's books                              | Public            |
| POST   | `/authors`               | Create an author                                    | LIBRARIAN, ADMIN  |
| PUT    | `/authors/{id}`          | Update an author                                    | LIBRARIAN, ADMIN  |
| DELETE | `/authors/{id}`          | Delete an author with no books (409 otherwise)      | ADMIN             |

Books can be sorted by `id`, `title`, `isbn`, `genre`, `publishedYear` and `author`.

### Example

```bash
# Create an author (librarian)
curl -u librarian:librarian123 -H "Content-Type: application/json" \
  -d '{"name": "Martin Fowler", "bio": "Author of Refactoring"}' \
  http://localhost:8080/api/v1/authors

# Create a book for that author (use the id returned above)
curl -u librarian:librarian123 -H "Content-Type: application/json" \
  -d '{"title": "Refactoring", "isbn": "978-0134757599", "genre": "Programming", "publishedYear": 2018, "authorId": 1}' \
  http://localhost:8080/api/v1/books

# Search: programming books whose title contains "java", newest first
curl "http://localhost:8080/api/v1/books?title=java&genre=programming&sort=publishedYear,desc&page=0&size=10"
```

Example response:

```json
{
  "content": [
    {
      "id": 1,
      "title": "Effective Java",
      "isbn": "9780134685991",
      "genre": "Programming",
      "publishedYear": 2018,
      "author": { "id": 1, "name": "Joshua Bloch" }
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true,
  "sort": "publishedYear,DESC"
}
```

Every error uses the same shape:

```json
{
  "timestamp": "2026-01-01T10:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/books",
  "fieldErrors": [
    { "field": "isbn", "message": "must be a valid ISBN-10 or ISBN-13" }
  ]
}
```

## Security

The API uses stateless HTTP Basic authentication with two built-in users:

| Role        | Can do                         | Username env var      | Password env var      |
|-------------|--------------------------------|-----------------------|-----------------------|
| `LIBRARIAN` | Read, create, update           | `LIBRARIAN_USERNAME`  | `LIBRARIAN_PASSWORD`  |
| `ADMIN`     | Everything, including delete   | `ADMIN_USERNAME`      | `ADMIN_PASSWORD`      |

Outside the `dev` profile the passwords have no defaults, so the app will not start until they are set. The `dev` profile uses `admin/admin123` and `librarian/librarian123`, and so does `docker-compose.yml` unless you override them in `.env`. Use HTTPS in any real deployment, because Basic auth sends credentials with every request.

HTTP Basic was chosen over JWT because it keeps the project small and easy to test. The security rules live in one class (`SecurityConfig`), so a JWT resource server could be added later without touching the controllers.

## Configuration

| Variable                                     | Default                                    | Description               |
|----------------------------------------------|--------------------------------------------|---------------------------|
| `DB_URL`                                     | `jdbc:postgresql://localhost:5432/library` | JDBC URL                  |
| `DB_USERNAME`                                | `library`                                  | Database user             |
| `DB_PASSWORD`                                | *(empty)*                                  | Database password         |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD`          | `admin` / *(required)*                     | Admin credentials         |
| `LIBRARIAN_USERNAME` / `LIBRARIAN_PASSWORD`  | `librarian` / *(required)*                 | Librarian credentials     |
| `PORT`                                       | `8080`                                     | HTTP port                 |

Profiles:

- **default**: PostgreSQL from the variables above. Hibernate validates the Flyway-managed schema.
- **dev**: in-memory H2 with sample data, the H2 console at `/h2-console`, and local credentials
- **test**: in-memory H2 used by the test suite

## Running

### Prerequisites

Java 17+. Maven is optional because the wrapper is included. Docker is needed for the container setup.

### Locally (H2, no database needed)

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### Locally against PostgreSQL

```bash
export DB_URL=jdbc:postgresql://localhost:5432/library DB_USERNAME=library DB_PASSWORD=secret
export ADMIN_PASSWORD=change-me LIBRARIAN_PASSWORD=change-me-too
./mvnw spring-boot:run
```

### Docker

```bash
cp .env.example .env    # optional: set your own passwords
docker compose up --build
```

This starts PostgreSQL 16 and the API on http://localhost:8080. Flyway creates the schema on first start.

To build only the image:

```bash
docker build -t library-management-api .
```

### Tests

```bash
./mvnw verify
```

This runs the unit, controller, repository and integration tests on H2 and enforces the coverage gate. The HTML coverage report is written to `target/site/jacoco/index.html`.

## API documentation

With the app running:

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

Use the **Authorize** button in Swagger UI to enter Basic credentials for write operations.

## Tech stack

Java 17 · Spring Boot 3.5 · Spring Web · Spring Data JPA · Spring Security · Bean Validation · Flyway · PostgreSQL · H2 · springdoc-openapi · JUnit 5 · Mockito · JaCoCo · Docker · GitHub Actions

## Future improvements

- **JWT authentication** as an OAuth 2.0 resource server, replacing HTTP Basic (the rules already live in one `SecurityConfig` class).
- **Borrowing and returns**: members, loans and due dates on top of the catalogue.
- **Caching** for frequently read books and authors.
- **Full-text search** in PostgreSQL instead of `contains` matching.
