# Vehicle Service

A REST web service that provides CRUD access to vehicle records stored in a relational database.
Vehicles are identified by their VIN, which is unique and case-insensitive.

## Tech stack

| Area | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 4.2 (Spring Web MVC) |
| Persistence | Spring Data JPA / Hibernate |
| Database | H2 (in-memory) |
| Validation | Jakarta Bean Validation (Hibernate Validator) |
| JSON | Jackson |
| Build | Maven (via the included Maven Wrapper) |
| Tests | JUnit 5, Mockito, AssertJ, Spring MockMvc |

## Prerequisites

- **JDK 17 or newer** 

## Build, run and test

All commands are run from the project root.

```bash
# Run all tests
./mvnw test

# Build the runnable JAR (also runs the tests)
./mvnw clean package

# Start the service on http://localhost:8080
./mvnw spring-boot:run
```
> **Note:** the database is in memory, so all data is lost when the service stops.

While the service is running, the H2 console is available at `http://localhost:8080/h2-console`

## API

Base URL: `http://localhost:8080`

| Method | URI | Success | Request body | Response body |
|---|---|---|---|---|
| `GET` | `/vehicle` | `200 OK` | — | JSON array of all vehicles |
| `POST` | `/vehicle` | `201 Created` | Vehicle JSON | The created vehicle, including its `id`; `Location` header points to `/vehicle/{vin}` |
| `GET` | `/vehicle/{vin}` | `200 OK` | — | The vehicle |
| `PUT` | `/vehicle/{vin}` | `200 OK` | Vehicle JSON | The updated vehicle |
| `DELETE` | `/vehicle/{vin}` | `204 No Content` | — | — |

### Validation rules

| Field | Type | Rules |
|---|---|---|
| `vin` | string | required, max 64 characters, unique (case-insensitive) |
| `manufacturerName` | string | required, max 255 characters |
| `description` | string | optional, max 1000 characters |
| `horsePower` | integer | required, greater than 0 |
| `modelName` | string | required, max 255 characters |
| `modelYear` | integer | required, between 1886 and 2100 |
| `purchasePrice` | decimal | required, ≥ 0, at most 10 integer digits and 2 decimal places |
| `fuelType` | string | required, max 255 characters |

`id` is assigned by the system and is ignored if sent by the client.

### Errors

Every error response has the same JSON shape:

```json
{
  "timestamp": "2026-12-08T22:00:55.967Z",
  "status": 422,
  "error": "Unprocessable Content",
  "message": "Validation failed",
  "path": "/vehicle",
  "errors": [
    { "field": "horsePower", "message": "horsePower must be greater than 0" },
    { "field": "vin", "message": "vin is required" }
  ]
}
```

`errors` is only present when specific fields are invalid.

| Status | When |
|---|---|
| `400 Bad Request` | The body cannot be parsed as a JSON vehicle (malformed JSON, empty body, `null`, an array) |
| `404 Not Found` | No vehicle with the given VIN |
| `409 Conflict` | `POST` with a VIN that already exists (case-insensitive) |
| `422 Unprocessable Content` | The JSON was parsed, but fields are missing or invalid, a field has the wrong type (e.g. `"horsePower": "abc"`), or the VIN in a `PUT` body differs from the VIN in the URL |
| `405` / `415` | Unsupported HTTP method / `Content-Type` other than `application/json` |
| `500 Internal Server Error` | Unexpected error (logged on the server; no internal details are returned) |

## Project structure

```
src/main/java/com/luna/vehicleservice/
├── VehicleServiceApplication.java   Entry point (@SpringBootApplication)
├── controller/   VehicleController        HTTP endpoints, status codes
├── dto/          VehicleRequest            Input JSON + validation rules
│                 VehicleResponse           Output JSON (includes id)
├── service/      VehicleService            Business rules, transactions
├── repository/   VehicleRepository         Spring Data JPA data access
├── model/        Vehicle                   JPA entity mapped to the VEHICLE table
└── exception/    GlobalExceptionHandler    Maps exceptions to HTTP status + ApiError JSON
                  ApiError                  Error response body
                  VehicleNotFoundException, DuplicateVinException, VinMismatchException

src/main/resources/application.properties   Database and JPA configuration
```

Request flow: `Controller → Service → Repository → H2`.
Errors are thrown as exceptions in the service and translated to HTTP responses in one place, `GlobalExceptionHandler`.

## Design decisions

- **H2 in-memory database.** The service runs with zero setup and the tests are self-contained.
  The trade-off is that data is not persisted and H2 is not intended for production.
- **Generated `id` plus unique VIN.** The spec asks the system to assign a unique identifier, so each
  vehicle gets a database-generated `id`. The VIN stays the business key used in URLs and is protected
  by a unique constraint.
- **Case-insensitive VIN.** VINs are trimmed and stored in upper case, and every lookup normalizes the
  VIN the same way. This makes the database's ordinary unique constraint effectively case-insensitive
  and works the same on any database.
- **Duplicate check plus database constraint.** `POST` checks whether the VIN exists, and the unique
  constraint catches the rare case of two simultaneous requests with the same VIN. Both return `409`.
- **Separate DTOs and entity.** Clients cannot set `id`, validation rules live on the input type, and the
  API shape is independent of the database schema.
- **`PUT` replaces the whole vehicle.** All fields are replaced (an omitted optional `description`
  becomes `null`). The VIN in the body must match the VIN in the URL, otherwise `422`.
- **400 vs 422.** `400` means the body could not be read as a vehicle at all. If the JSON is valid but an
  attribute is missing, invalid or of the wrong type, the response is `422`, as the spec describes for
  "null or malformed attributes".
- **`BigDecimal` for `purchasePrice`** to avoid floating-point rounding errors with money.

## Testing

```bash
./mvnw test
```

- **`VehicleServiceTest`** — unit tests for the business rules, using a Mockito mock of the repository
  (VIN normalization, not found, duplicates, PUT rules).
- **`VehicleControllerIntegrationTest`** — starts the full application with the in-memory database and
  sends HTTP requests through MockMvc, checking status codes, headers and JSON bodies for every endpoint
  and every error case (400, 404, 409, 422).
