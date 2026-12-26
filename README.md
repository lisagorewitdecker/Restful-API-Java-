# RESTful API Java

A REST API for managing products, built with Java 17, Spring Boot 4.2.1, Spring MVC, Spring Data JPA, PostgreSQL, and Spring Security.

## Requirements

- JDK 17 or later
- PostgreSQL

Maven does not need to be installed: the included Maven wrapper (`./mvnw`, or `mvnw.cmd` on Windows) downloads the correct Maven version on first use.

Create a PostgreSQL database for the application (the example configuration below uses `products_db`). Hibernate updates the schema at startup.

## Configuration

The application reads its database settings and JWT signing key from environment variables. Set them in the shell where you will run Maven:

```bash
export DB_URL='jdbc:postgresql://localhost:5432/products_db'
export DB_USERNAME='postgres'
export DB_PASSWORD='your-database-password'
export JWT_SECRET="$(openssl rand -base64 32)"
```

`JWT_SECRET` must be a Base64-encoded key of at least 32 bytes. Keep the same value between restarts if you need tokens signed with that key to remain verifiable. Do not commit real credentials or secret keys.

Spring Security also accepts `SPRING_SECURITY_USER_NAME` and `SPRING_SECURITY_USER_PASSWORD` to set the HTTP Basic username and password. If they are not set, Spring Boot uses the default username `user` and prints a generated password in the application startup log. Use explicit credentials for local testing, and do not rely on the generated default in a deployed environment.

## Build, test, and run

Run the test suite:

```bash
./mvnw test
```

Start the application after configuring the environment variables and creating the database:

```bash
./mvnw spring-boot:run
```

Alternatively, build an executable JAR and run it:

```bash
./mvnw package
java -jar target/restful-api-java-0.0.1-SNAPSHOT.jar
```

The application listens on `http://localhost:8080` by default. Open that address to use the browser login page and product manager. The authenticated API endpoint list is available as JSON at `http://localhost:8080/api`.

## Authentication and CSRF

The product routes and the endpoint directory require authentication. The login endpoint is public so the browser UI and API clients can obtain a token. HTTP Basic authentication can be used directly, for example:

```bash
curl --user "$SPRING_SECURITY_USER_NAME:$SPRING_SECURITY_USER_PASSWORD" \
  http://localhost:8080/api/products
```

The browser UI at `/` has a login form and a product manager for listing, creating, editing, and deleting products. Sign in with the configured Spring Security username and password; the page uses a Bearer token for product changes.

Obtain a Bearer token by sending the configured HTTP Basic username and password to the login endpoint:

```bash
TOKEN="$(jq -n --arg username "$SPRING_SECURITY_USER_NAME" \
  --arg password "$SPRING_SECURITY_USER_PASSWORD" \
  '{username: $username, password: $password}' | \
  curl --fail --silent --show-error \
    --header 'Content-Type: application/json' \
    --data-binary @- http://localhost:8080/api/auth/login | jq -r .accessToken)"
```

The response contains `accessToken`, `tokenType` (`Bearer`), and `expiresIn` (seconds). Include the token in the `Authorization` header on API requests:

```bash
curl --header "Authorization: Bearer $TOKEN" http://localhost:8080/api/products
```

The token is signed with `JWT_SECRET`, expires after 10 hours, and is verified against the configured Spring Security user. `POST /api/auth/login` accepts a JSON `username` and `password`; invalid credentials return `401 Unauthorized` and blank credentials return `400 Bad Request`.

Spring Security's default CSRF protection remains enabled. Authenticated requests with a Bearer token do not require a CSRF token; HTTP Basic `POST`, `PUT`, and `DELETE` requests still require one. HTTP Basic remains available for requests such as `GET /api/products`.

## Product API

All routes are under `/api/products`. Product create and update requests use this JSON shape:

```json
{
  "name": "Widget",
  "price": 12.5
}
```

Names must be non-blank and between 2 and 100 characters. Prices must be at least `0.01`. Invalid request bodies return `400 Bad Request`.

| Method | Path | Successful response |
| --- | --- | --- |
| `GET` | `/api/products` | `200 OK` with the product list |
| `GET` | `/api/products/{id}` | `200 OK` with the product, or `404 Not Found` |
| `POST` | `/api/products` | `201 Created` with the created product and a `Location` header |
| `PUT` | `/api/products/{id}` | `200 OK` with the updated product, or `404 Not Found` |
| `DELETE` | `/api/products/{id}` | `204 No Content`, or `404 Not Found` |

Product representations include `id`, `name`, and `price` fields.

If PostgreSQL cannot be reached, product routes return `503 Service Unavailable` with a JSON problem description after a connection timeout of about 5 seconds. Requests succeed again once the database is back.

## Project information

- Security reporting instructions: [SECURITY.md](SECURITY.md)
- License: [LICENSE](LICENSE)