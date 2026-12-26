# RESTful API Java

A REST API for managing products, built with Java 17, Spring Boot 4.2.1, Spring MVC, Spring Data JPA, PostgreSQL, and Spring Security.

## Requirements

- JDK 17 or later
- Maven 3.9 or later
- PostgreSQL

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
mvn test
```

Start the application after configuring the environment variables and creating the database:

```bash
mvn spring-boot:run
```

The API listens on `http://localhost:8080` by default.

## Authentication and CSRF

All API routes require authentication under Spring Security's default configuration. HTTP Basic authentication can be used, for example:

```bash
curl --user "$SPRING_SECURITY_USER_NAME:$SPRING_SECURITY_USER_PASSWORD" \
  http://localhost:8080/api/products
```

The application also contains a `JwtService` for generating and validating JWTs using `JWT_SECRET`, but it is not currently connected to an HTTP security filter. Bearer-token authentication is therefore not enabled for API requests.

Spring Security's default CSRF protection is enabled. `POST`, `PUT`, and `DELETE` requests need a valid CSRF token in addition to authentication; HTTP Basic credentials alone are not sufficient. The project does not currently expose a dedicated endpoint for obtaining a CSRF token.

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

## Project information

- Security reporting instructions: [SECURITY.md](SECURITY.md)
- License: [LICENSE](LICENSE)