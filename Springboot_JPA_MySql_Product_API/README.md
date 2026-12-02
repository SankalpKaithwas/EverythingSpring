# 🛒 Product API — Spring Boot 4 REST API with JPA, MySQL, Spring Security & OpenAPI

A complete, production-style **RESTful CRUD API** for managing products, built with **Spring Boot 4.1.2**, **Spring Data JPA (Hibernate)** and **MySQL**. It demonstrates the patterns you actually need in a real backend: DTO layering with validation, a unified response envelope, centralized exception handling, JSON/XML content negotiation, pagination, HTTP Basic security with role-based authorization, custom security error responses, and rich OpenAPI documentation.

---

## ✨ Features

- **Full CRUD** — Create, Read (all / by id), Update (PUT), Partial Update (PATCH) and Delete of products
- **Custom query endpoints** — keyword search, max-price filter, and min/max price-range filter, powered by Spring Data JPA derived query methods and a custom JPQL query
- **Pagination & sorting** — `Pageable` support with sensible defaults via `@PageableDefault`, wrapped in a custom `PagedResponse` envelope (`{ Content, Page: { Size, Number, TotalElements, TotalPages } }`)
- **JSON and XML support** — content negotiation on every endpoint based on the `Accept` / `Content-Type` headers
- **Unified response envelopes**
  - Success: `ApiResponse<T>` → `{ Success, Message, Data, Timestamp }`
  - Errors: `ErrorResponse<T>` → `{ StatusCode, Message, Errors, Timestamp }`
  - All output is serialized in **PascalCase** via a global `UPPER_CAMEL_CASE` naming strategy
- **Spring Security (HTTP Basic)** — stateless configuration, in-memory users loaded from properties, `USER` role for reads, `ADMIN` role for writes
- **Custom security error responses** — `RestAuthenticationEntryPoint` (401) and `RestAccessDeniedHandler` (403) render the same error envelope as the rest of the API, in JSON *or* XML based on the client's `Accept` header
- **Centralized exception handling** — a `@RestControllerAdvice` maps validation failures (400), malformed bodies, missing resources (404), duplicates (409), invalid sort properties, and unexpected errors (500) into consistent error payloads, with the exception message never leaked to clients on 500s
- **Bean Validation** — Jakarta Validation annotations on request DTOs with a compact-constructor normalization step (trimming, scale correction)
- **OpenAPI / Swagger UI** — springdoc integration with a configured **Authorize button** for HTTP Basic, reusable composed annotations for documented error responses, and `@ParameterObject` so `Pageable` parameters appear as individual query params (see [API Documentation](#-api-documentation-springdoc--swagger-ui))
- **Automatic test data** — a `CommandLineRunner` seeder inserts ~60 realistic products on startup (disabled in the `test` profile)
- **Test coverage examples** — `@WebMvcTest` unit tests (mocked service, full security matrix) and a `@SpringBootTest` + `MockMvc` end-to-end integration test with transactional rollback

---

## 🧰 Tech Stack

| Layer | Technology |
|---|---|
| Framework | Spring Boot 4.1.2 (Spring MVC) |
| Persistence | Spring Data JPA, Hibernate|
| Database | MySQL |
| Security | Spring Security 7, HTTP Basic, BCrypt password encoding |
| Serialization | Jackson 3 (JSON + XML mappers, PascalCase strategy) |
| Validation | Jakarta Bean Validation (`spring-boot-starter-validation`) |
| API Documentation | springdoc-openapi (Swagger UI) |
| Testing | JUnit 6, MockMvc, Mockito, Spring Security Test (`httpBasic`, `@WithMockUser`) |
| Build | Maven |

---

## 🚀 Getting Started

### Prerequisites

- **Java 17+** (or the JDK version required by Spring Boot 4)
- **Maven 3.8+**
- **MySQL 8.0+**

### Configuration

Credentials are injected from properties, so nothing is hard-coded. Add the following to `src/main/resources/application.properties` (or supply them as environment variables / program arguments):

```properties
app.security.admin.username=admin
app.security.admin.password=admin123
app.security.user.username=user
app.security.user.password=user123
```

> 💡 Spring's property resolution order means **command-line arguments and environment variables override the file** — e.g. start the app with `--app.security.admin.password=other` or set `APP_SECURITY_ADMIN_PASSWORD=other`. Passwords are BCrypt-encoded at startup by the `PasswordEncoder` bean.

### Run the application

```bash
mvn spring-boot:run
```

The API is available at `http://localhost:8080`. On first startup the `DataSeeder` populates the database if it's empty — you'll see the seeded products immediately, no manual POSTs required.

> ⚠️ Once `spring-boot-starter-security` is on the classpath, **every request requires authentication** — including Swagger requests (the docs endpoints themselves are `permitAll`, but calling a secured operation still needs credentials).

---

## 📚 API Documentation (springdoc / Swagger UI)

Interactive docs are publicly browsable in local/dev environments (no authentication needed to *view*):

- **Swagger UI:** `http://localhost:8080/swagger-ui/index.html` (also reachable via the `/swagger-ui.html` redirect)
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

### Disabling Docs in Production

Exposing full API schemas in production increases the attack surface. Both endpoints are enabled by default in `application.properties` for local development and disabled in `application-prod.properties`:

```properties
springdoc.api-docs.enabled=false
springdoc.swagger-ui.enabled=false
```

### How the docs are wired up

`OpenApiConfig` centralizes the OpenAPI definition:

```java
@Configuration
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic")
@OpenAPIDefinition(security = @SecurityRequirement(name = "basicAuth"),
    info = @Info(title = "Product API", version = "1.2.3"))
public class OpenApiConfig { }
```

- **Authorize button** — `@SecurityScheme(name = "basicAuth", type = HTTP, scheme = "basic")` tells Swagger UI to prompt for a username/password and send them as an `Authorization: Basic ...` header.
- **Global security requirement** — `@OpenAPIDefinition(security = @SecurityRequirement(name = "basicAuth"))` marks every operation as secured so Swagger actually attaches the credentials. The `name` must match in **both** places — it is only an identifier linking the scheme and the requirement.

### Reusable error-response annotations

Instead of repeating `@ApiResponses` on every method, the `docs` package defines small composed annotations that each document one error scenario:

| Annotation | Documents |
|---|---|
| `@CommonErrorResponses` | 401 + 500 (applied at **class level** on `ProductController`, so every endpoint inherits them) |
| `@NotFoundResponse` | 404 — product not found |
| `@BadRequestResponse` | 400 — validation failed, malformed body, invalid parameter |
| `@ConflictResponse` | 409 — duplicate product name |
| `@ForbiddenResponse` | 403 — ADMIN role required |

Each one points the response body at the shared `ErrorResponse` schema via `@Schema(implementation = ErrorResponse.class)`, so the docs show exactly what the API returns.

> ⚠️ **springdoc gotcha:** springdoc builds the default success response (the 200 and its schema, taken from the method's return type) only when the method has *no* explicit responses — and a class-level `@ApiResponses` counts as explicit for every method. That's why `@ResponseStatus(HttpStatus.OK)` etc. is deliberately repeated on each controller method: it keeps the documented success status equal to the one actually returned.

### Documenting complex parameters

- `@ParameterObject` on the `Pageable` argument tells springdoc to list `page`, `size` and `sort` as individual query parameters in the docs instead of a single object-valued parameter. It affects documentation only — runtime behavior is unchanged.
- `@PageableDefault(page = 0, size = 5, sort = "id")` supplies the defaults shown when the client omits the query params.

---

## 🔐 Security

Security is configured in `SecurityConfig` with a stateless `SecurityFilterChain`:

| Concern | Behavior |
|---|---|
| Authentication | HTTP Basic (`Authorization: Basic base64(user:pass)`) |
| Sessions | `STATELESS` — no `JSESSIONID`, every request evaluated via its header |
| CSRF | Disabled (appropriate for a token/header-based REST API, not browser forms) |
| `GET /api/products/**` | Requires `USER` **or** `ADMIN` role |
| `POST / PUT / PATCH / DELETE` | Requires `ADMIN` role only |
| `/v3/api-docs/**`, `/swagger-ui/**`, `/swagger-ui.html` | Public |
| Everything else | Denied |

Notes on the implementation:

- `hasRole("ADMIN")` is matched against the authority `ROLE_ADMIN` — Spring adds the `ROLE_` prefix itself.
- Authorization runs **inside the security filter chain, before the request reaches the controller**, so an unauthorized user is rejected before the service could even report "not found".
- The default Boot generated-password log line disappears because a custom `UserDetailsService` replaces Boot's default auto-configuration.

### Authentication / authorization error format

Because security rejects requests before they reach `@RestControllerAdvice`, two dedicated components render security errors in the **same envelope** as business errors:

- `RestAuthenticationEntryPoint` → **401 Unauthorized** (missing/invalid credentials), including the `WWW-Authenticate: Basic` header
- `RestAccessDeniedHandler` → **403 Forbidden** (authenticated but insufficient role)

Both inspect the `Accept` header and respond in XML when the client asks for `application/xml`, otherwise JSON.

Example — calling `POST /api/products` as the `USER` role:

```json
{
  "StatusCode": 403,
  "Message": "Access denied",
  "Timestamp": "2026-11-27T10:15:30.123"
}
```
Example — calling `POST /api/products` as `none` role:

```xml
<ErrorResponse>
	<StatusCode>401</StatusCode>
	<Message>Authentication required</Message>
	<Timestamp>2026-11-27T17:14:47.9396689</Timestamp>
</ErrorResponse>
```
---

## 📡 API Endpoints

All endpoints below live under `/api/products`. For simplicity, examples assume JSON. Every endpoint also works with XML (see [Content Negotiation](#🔄-content-negotiation)).

### Product CRUD

| Method | Path | Role | Description |
|---|---|---|---|
| `GET` | `/api/products` | USER, ADMIN | Fetch all products |
| `POST` | `/api/products` | ADMIN | Create a product (expects JSON or XML body) |
| `GET` | `/api/products/{id}` | USER, ADMIN | Fetch a product by id |
| `PUT` | `/api/products/{id}` | ADMIN | Full update — send the entire representation |
| `PATCH` | `/api/products/{id}` | ADMIN | Partial update — send only `name`, `price`, or both |
| `DELETE` | `/api/products/{id}` | ADMIN | Delete a product by id |

### Query endpoints

| Method | Path | Role | Description |
|---|---|---|---|
| `GET` | `/api/products/search?productName=mouse` | USER, ADMIN | Case-insensitive "contains" search by name |
| `GET` | `/api/products/filter?maxPrice=50.0` | USER, ADMIN | All products with price ≤ maxPrice |
| `GET` | `/api/products/range?min=20&max=100` | USER, ADMIN | Products within an inclusive price range |
| `GET` | `/api/products/paged?page=0&size=3&sort=price,desc` | USER, ADMIN | Paginated, sortable listing (pages are **zero-indexed**) |

> An empty `productName` in `/search` is rejected with `400 Bad Request`; a `min > max` in `/range` is likewise rejected with a clear message.

### Example requests

Create a product (Admin):

```bash
curl --request POST \
  --url http://localhost:8080/api/products \
  --header 'Authorization: Basic YWRtaW46YWRtaW51c2Vy' \
  --header 'Content-Type: application/json' \
  --data '{
  "name": "Product_Name",
  "price": 123.99
}'
  
  
curl --request POST \
  --url http://localhost:8080/api/products \
  --header 'Authorization: Basic YWRtaW46YWRtaW51c2Vy' \
  --header 'Content-Type: 	/xml' \
  --data '<Product>
  <name>Product_Name</name>
  <price>7.45</price>
</Product>'
  
```

Success response — `201 Created`:

```json
{
  "Success": true,
  "Message": "Product Created Successfully",
  "Data": { "Id": 1, "Name": "Gaming Headset", "Price": 89.99 },
  "Timestamp": "2026-11-27T10:00:00.000"
}
```

Partial update (Admin) — change only the price:

```bash
curl --request PATCH \
  --url http://localhost:8080/api/products/112 \
  --header 'Authorization: Basic YWRtaW46YWRtaW51c2Vy' \
  --header 'Content-Type: application/json' \
  --data '{"price":123}'
  
  
curl --request PATCH \
  --url http://localhost:8080/api/products/112 \
  --header 'Authorization: Basic YWRtaW46YWRtaW51c2Vy' \
  --header 'Content-Type: application/xml' \
  --data '<Product>
<price>12.33</price>
</Product>'
```

Search as a normal user:

```bash
curl --request GET \
  --url 'http://localhost:8080/api/products/search?productName=Monitor' \
  --header 'Accept: application/xml' \
  --header 'Authorization: Basic dXNlcjp0ZXN0dXNlcg=='
```

Paginated listing — request - response shape:

Request - 
```bash

curl --request GET \
  --url 'http://localhost:8080/api/products/paged?page=0&size=5' \
  --header 'Accept: application/json' \
  --header 'Authorization: Basic YWRtaW46YWRtaW51c2Vy'
```

Response - 
```json

{
  "Success": true,
  "Message": "Operation successful",
  "Data": {
    "Content": [ { "Id": 6, "Name": "USB-C Hub", "Price": 25.50 } ],
    "Page": { "Size": 5, "Number": 0, "TotalElements": 60, "TotalPages": 12 }
  },
  "Timestamp": "2026-11-27T10:20:00.000"
}
```

---

## 🔄 Content Negotiation

Controllers declare both media types:

```java
@RequestMapping(path = "/api/products",
    produces = { MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE })
```

- Client sends `Accept: application/json` → JSON response
- Client sends `Accept: application/xml` → XML response
- No `Accept` header → defaults to JSON

The same applies to request bodies on `POST`/`PUT`/`PATCH` via `consumes`. Both the JSON and XML mappers share identical customization (`JsonConfig` / `XmlConfig`): case-insensitive property acceptance and `UPPER_CAMEL_CASE` output.

> 💡 DTO fields use `@JsonProperty` (not `@JacksonXmlProperty`) so a single annotation works for **both** JSON and XML.

---

## ⚠️ Error Handling

A single `@RestControllerAdvice` (`GlobalExceptionHandler`) converts all failures into the shared `ErrorResponse` envelope:

| Scenario | Status | Example |
|---|---|---|
| Bean Validation fails (`@Valid` on request DTO) | 400 | `"Errors": { "Name": ["Product name is required..."], "Price": [...] }` |
| Malformed / missing request body | 400 | `"Errors": "Malformed request body"` |
| Blank search term, `min > max`, PATCH with no fields | 400 | `BadRequestException` message |
| Unknown resource (id, unmapped URL) | 404 | exception message / Spring's own detail |
| Duplicate product name (service or DB unique constraint) | 409 | `"Request conflicts with existing data"` |
| Invalid sort property on `/paged` (e.g. `?sort=foo`) | 400 | `"Invalid Sort property: foo"` |
| Any unexpected exception | 500 | fixed generic message — the real cause is **logged, never sent to the client** |

Design notes:

- Validation field errors are capitalized (`Name`, `Price`) and grouped per field in a `LinkedHashMap` to preserve order.
- `handleExceptionInternal` wraps *every other* Spring MVC failure (type mismatches, missing params, 405, 415 …) in the same envelope, using the HTTP reason phrase with a fallback for non-standard status codes.
- The 500 handler deliberately hides the exception details — a test asserts the response body never contains the original exception text.

Sample error (404):

```json
{
  "StatusCode": 404,
  "Message": "Not Found",
  "Errors": "Product not found with id: 999",
  "Timestamp": "2026-11-27T10:05:00.000"
}
```

---

## 🧱 Project Structure

```
src/main/
├── java/com/example/
├── ProductApiApplication.java                     # @SpringBootApplication entry point
└── springBoot/jpa/h2/
│     ├── DataSeeder.java                            # CommandLineRunner seeding ~60 products (profile "!test")
│     ├── config/
│     │   ├── SecurityConfig.java                    # Filter chain, users, password encoder
│     │   ├── RestAuthenticationEntryPoint.java      # 401 → ErrorResponse (JSON/XML)
│     │   ├── RestAccessDeniedHandler.java           # 403 → ErrorResponse (JSON/XML)
│     │   ├── JsonConfig.java                        # Jackson JSON mapper customization
│ │ │     │   ├── XmlConfig.java                         # Jackson XML mapper customization
│ │     │   └── OpenApiConfig.java                     # Authentication using Http Basic for springdoc
    ├── controller/
    │   └── ProductController.java                 # All REST endpoints
    ├── docs/
    │   ├── CommonErrorResponses.java              # Reusable 401 + 500 (class-level)
    │   ├── NotFoundResponse.java                  # Reusable 404
    │   ├── BadRequestResponse.java                # Reusable 400
    │   ├── ConflictResponse.java                  # Reusable 409
    │   └── ForbiddenResponse.java                 # Reusable 403
    ├── dto/
    │   ├── ProductRequest.java                    # Create/update payload (validated)
    │   ├── ProductPatchRequest.java               # Partial-update payload (all fields optional)
    │   ├── ProductResponse.java                   # Outgoing DTO with fromEntity() mapper
    │   ├── PagedResponse.java                     # Pagination envelope { Content, Page }
    │   └── PageInfo.java                          # Page metadata { Size, Number, TotalElements, TotalPages }
    ├── exceptions/
    │   ├── GlobalExceptionHandler.java            # @RestControllerAdvice for all errors
    │   ├── ErrorResponse.java                     # Shared error envelope
    │   ├── ResourceNotFoundException.java         # → 404
    │   ├── ResourceConflictException.java         # → 409
    │   └── BadRequestException.java               # → 400
    ├── model/
    │   ├── Product.java                           # JPA entity (@JsonRootName "Product")
    │   └── ApiResponse.java                       # Success envelope { Success, Message, Data, Timestamp }
    └── service/
        └── ProductService.java                    # Business logic, transactions, logging
	└── resources/
    ├── application.properties             # Default / local configuration
    ├── application-prod.properties        # Production overrides (disables Swagger/OpenAPI)
    └── application-test.properties        # Test profile configuration	
```

---

## 🗃️ Domain Model

The `Product` entity maps to the `products` table with a **unique constraint on `name`** (`uk_products_name`), enforced both in the database and proactively by the service layer via `existsByNameEqualsIgnoreCase` (case-insensitive duplicate checks give friendlier 409 responses than raw database violations).

| Column | Type | Constraints |
|---|---|---|
| `id` | BIGINT | PK, `GenerationType.IDENTITY` (auto-increment) |
| `name` | VARCHAR | NOT NULL, UNIQUE |
| `price` | DECIMAL(10,2) | NOT NULL |

`GenerationType.IDENTITY` forces Hibernate to execute the INSERT immediately on `save()` so the generated id can be returned in the response.

The repository layer shows both styles of Spring Data querying:

- **Derived queries** — `findByNameContainingIgnoreCase`, `findByPriceLessThanEqual`, `existsByNameIgnoreCaseAndIdNot`
- **Custom JPQL** — `@Query("SELECT p FROM Product p WHERE p.price BETWEEN :min AND :max")`

---

## ✅ Validation Rules

`ProductRequest` (create / full update):

- `name` — required (`@NotBlank`), 2–100 characters (`@Size`)
- `price` — required (`@NotNull`), must be positive (`@Positive`), ≤ 8 integer digits and 2 decimal places (`@Digits`)

`ProductPatchRequest` (partial update):

- All fields optional — sending `null` for both is rejected as a bad request
- No `@NotBlank`/`@NotNull` on purpose: an absent field means "don't change this", which would contradict partial-update semantics

Both records use a **compact constructor** to normalize input before validation runs: names are trimmed, and prices with fewer than 2 decimals are rescaled (`89.9` → `89.90`). Because Jackson instantiates records through the constructor, `@Valid` sees the already-normalized object — validation is applied to exactly what the controller and service receive.

---

## 🧪 Testing

Two complementary test classes demonstrate the standard layered approach:

### Unit slice — `ProductControllerUnitTest`

`@WebMvcTest(ProductController.class)` boots only the web layer; the service is mocked with `@MockitoBean` and the database is never touched. Security is active via `@Import(SecurityConfig.class, ...)` and exercised explicitly:

| Test | Expects |
|---|---|
| GET all as ADMIN (class-level `@WithMockUser`) | 200 + PascalCase envelope |
| GET all as USER | 200 (reads allowed) |
| GET all anonymous / wrong credentials (`@WithAnonymousUser`, `httpBasic(..., "wrongpassword")`) | 401 + `"Authentication required"`, `verifyNoInteractions(productService)` |
| POST as USER | 403 + `"Access denied"`, no service interaction |
| POST valid body as ADMIN | 201 |
| POST invalid body | 400 with per-field `Errors` |
| GET missing id | 404 |
| Unmapped URIs | 404 with error payload |
| POST duplicate name | 409 |
| POST without body | 400 `"Malformed request body"` |
| Service throws `RuntimeException` | 500, and the body **must not contain** the exception message |
| `min > max` on `/range` | 400 |
| Invalid sort property on `/paged` | 400 `"Invalid Sort property: foo"` |
| Blank search term | 400 |

### Integration — `ProductControllerIntegrationTest`

`@SpringBootTest` + `@AutoConfigureMockMvc` with real security and a real (test-profile) database:

- Uses `SecurityMockMvcRequestPostProcessors.httpBasic(...)` with credentials resolved from `@Value`-injected properties — no hard-coded secrets in tests
- Creates a product via `POST`, then confirms persistence through `GET /search` — a genuine end-to-end round trip
- Verifies the public documentation endpoints: `/v3/api-docs` returns 200, `/swagger-ui.html` redirects (302), `/swagger-ui/index.html` returns 200
- Confirms unauthenticated calls to secured endpoints return 401
- `@Transactional` on the test class **rolls back every database write after each test**, keeping the database pristine
- Runs under the `test` profile (`@ActiveProfiles("test")`), which disables the `DataSeeder`

Run everything with:

```bash
mvn test
```

---

## 🎯 Design Decisions Worth Noting

- **DTOs everywhere** — entities never cross the API boundary; `ProductResponse.fromEntity(entity)` is the single mapping point
- **Exceptions instead of `Optional` leakage** — the service guarantees "if this method returns, the product exists"; the controller stays free of 404 plumbing
- **Envelope consistency** — success, business errors *and* security errors (401/403) all speak the same PascalCase envelope, in JSON and XML
- **Custom pagination envelope** — the `/paged` endpoint maps Spring Data's `Page` into `PagedResponse` (`Content` + `Page` metadata), so paginated output follows the same PascalCase conventions as everything else
- **Duplicate checks in two layers** — friendly 409 from the service, plus `DataIntegrityViolationException` handling as a safety net if the race slips through to the DB unique constraint
- **Reusable OpenAPI annotations** — one composed annotation per error status keeps controller method signatures tidy and the docs consistent
- **Logging discipline** — SLF4J placeholders with matching arguments; `request.getDescription(false)` logs only the URI, never the client's session details
- **`@Component` vs `@Bean`** — `@Component` on classes the project owns (entry point, handlers); `@Bean` for objects it constructs/configures itself (`BCryptPasswordEncoder`, the filter chain)

## 🔮 Possible Next Steps

- Swap the in-memory `UserDetailsService` for a database-backed one (a `users` entity/repository mirroring `ProductRepository`)
- Move from HTTP Basic to **JWT** authentication for a more realistic public-API setup
- Add actuator health/metrics endpoints with appropriate security rules
- Layer in integration tests for the remaining write paths, and Testcontainers when moving to a real database

---

## 📄 License

Choose and add a license appropriate for your project (e.g. MIT, Apache 2.0).
