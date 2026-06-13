# Payment Gateway Challenge

## Overview

This project is a Spring Boot implementation of the Checkout.com payment gateway challenge.

The goal of the exercise is to build a small API that allows a merchant to:

- Process a card payment through a simulated acquiring bank
- Retrieve a previously processed payment by id

The implementation focuses on alignment with the assignment requirements while keeping the code
clean, concise, and maintainable. The solution intentionally avoids production infrastructure that
would add complexity beyond the scope of the challenge, but it documents where those concerns would
matter in a real payment system.

## Setup

### Requirements

- JDK 17
- Docker
- Gradle wrapper included in the repository

### Start The Bank Simulator

The acquiring bank simulator is provided through Docker Compose:

```bash
docker-compose up
# If your Docker installation uses Compose v2, use:
# docker compose up
```

The bank simulator listens on `http://localhost:8080/payments`.

### Start The Payment Gateway

In a separate terminal, start the Spring Boot application:

```bash
./gradlew bootRun
```

The payment gateway listens on `http://localhost:8090`.

## API Design

### Endpoints And Data Models

#### Process Payment

```http
POST /api/payment
```

Request body:

```json
{
  "card_number": "4591228761000177",
  "expiry_month": 6,
  "expiry_year": 2029,
  "currency": "USD",
  "amount": 1000,
  "cvv": "617"
}
```

#### Retrieve Payment

```http
GET /api/payment/{id}
# {id}: UUID returned in the POST /api/payment response body
```

#### Successful Payment Response

Both endpoints return the **same payment response body** when successful:

```json
{
  "id": "675fc11f-ed55-41d3-9626-6e7b73ec3387",
  "status": "Authorized",
  "currency": "USD",
  "amount": 1000,
  "card_number_last_four": "0177",
  "expiry_month": 6,
  "expiry_year": 2029
}
```

The response only includes the last four card digits. It never returns the full card number, CVV, or
bank authorization code. The `status` field is `Authorized` when the bank authorizes the payment and
`Declined` when the bank declines it.

### Response Mapping

| Scenario                                       |                 HTTP status | Response                                                |
|------------------------------------------------|----------------------------:|---------------------------------------------------------|
| Payment authorized by bank                     |               `201 Created` | Payment response with `status: "Authorized"`            |
| Payment declined by bank                       |               `201 Created` | Payment response with `status: "Declined"`              |
| Payment retrieved by id                        |                    `200 OK` | Stored payment response                                 |
| Invalid payment request fields                 |           `400 Bad Request` | `Rejected` error response with validation errors        |
| Empty body, malformed JSON, or wrong JSON type |           `400 Bad Request` | `Rejected` error response with `Invalid request body`   |
| Invalid payment id format                      |           `400 Bad Request` | Error response with invalid parameter message           |
| Payment id not found                           |             `404 Not Found` | Error response with `Payment not found`                 |
| Bank simulator returns `400`                   | `500 Internal Server Error` | Error response with `Invalid request to bank API`       |
| Bank simulator returns `503`                   |   `503 Service Unavailable` | Error response with `Bank API is currently unavailable` |
| Bank simulator cannot be reached               |   `503 Service Unavailable` | Error response with `Unable to reach bank API`          |

Generic error response:

```json
{
  "message": "Payment not found"
}
```

Rejected error response:

```json
{
  "status": "Rejected",
  "message": "Invalid request body"
}
```

Rejected validation error response:

```json
{
  "status": "Rejected",
  "message": "Payment request validation failed",
  "errors": [
    "Card number is required",
    "Amount is required"
  ]
}
```

A payment is marked as `Rejected` only when the payment gateway rejects invalid merchant input
before calling the bank. Bank failures are not returned as `Rejected` because the merchant request
may be valid, but the gateway could not complete processing due to an upstream dependency failure.

### Validation Rules

Incoming payment requests are validated before the acquiring bank simulator is called.

| Field                            | Rules                                              |
|----------------------------------|----------------------------------------------------|
| `card_number`                    | Required, numeric, 14 to 19 digits                 |
| `expiry_month`                   | Required, value between 1 and 12                   |
| `expiry_year`                    | Required, value between 2000 and 2099              |
| `expiry_month` and `expiry_year` | Combined expiry date must not be in the past       |
| `currency`                       | Required, one of `GBP`, `USD`, `EUR`               |
| `amount`                         | Required, positive integer in minor currency units |
| `cvv`                            | Required, numeric, 3 to 4 digits                   |

Current-month expiry is accepted. This reflects the common card-processing interpretation that a
card remains valid until the end of its expiry month.

The expiry year is bounded to `2000-2099` as a pragmatic sanity check for the exercise. In a
production system, this rule would likely be driven by business policy.

## Code Design

The code is organized into small layers with clear responsibilities.

```mermaid
flowchart TD
  A["Merchant/API client"] --> B["PaymentGatewayController<br/>HTTP boundary and validation"]
  B --> C["PaymentGatewayService<br/>Payment workflow"]
  C --> D["BankClient<br/>Bank simulator HTTP integration"]
  D --> E["Acquiring bank simulator"]
  C --> F["PaymentsRepository<br/>In-memory payment storage"]
  C --> G["PaymentResponse<br/>Masked payment details"]
  B --> H["CommonExceptionHandler<br/>API error mapping"]
```

### Controller Layer

`PaymentGatewayController` owns the HTTP API boundary:

- Accepts payment creation and retrieval requests
- Applies request body validation
- Delegates business logic to the service layer
- Does not contain payment processing logic

### Service Layer

`PaymentGatewayService` owns the payment workflow:

- Calls the acquiring bank client for valid payment requests
- Maps bank authorization results to `Authorized` or `Declined`
- Creates payment responses with masked card details
- Stores successful authorized or declined payments
- Retrieves stored payments by id

### Bank Client Layer

`BankClient` owns the external bank simulator integration:

- Translates gateway payment requests into the bank simulator request format
- Sends the HTTP request to the configured bank API URL
- Maps bank `400` responses to an internal invalid bank request error
- Maps bank `503` responses and connectivity failures to bank unavailable errors

### Repository Layer

`PaymentsRepository` stores payments in an in-memory `ConcurrentHashMap`.

`ConcurrentHashMap` is used instead of a regular `HashMap` because the repository is a Spring
singleton and can be accessed by concurrent requests. This keeps the storage implementation simple
while avoiding basic thread-safety issues in the running application.

### Supporting Types

- Request and response DTOs separate the public API contract from the bank simulator contract
- `CommonExceptionHandler` centralizes error response mapping so other layers stay focused on their
  main responsibilities
- `CardDetailsFormatter` centralizes small card formatting operations, such as expiry date
  formatting and last-four extraction
- `PaymentStatus` controls the public status values: `Authorized`, `Declined`, and `Rejected`

### Assumptions And Tradeoffs

The implementation deliberately follows the supplied bank simulator contract. The gateway expects
the documented bank responses:

- `200 OK` with `authorized: true`
- `200 OK` with `authorized: false`
- `400 Bad Request` when the gateway sends an invalid request to the bank
- `503 Service Unavailable` when the bank is unavailable

Successful `200 OK` responses are assumed to follow the documented response shape. In production,
the gateway would defensively validate unexpected successful bank responses and map malformed
upstream responses to a controlled dependency error.

The repository remains in-memory because the specification explicitly states that a real database is
not required. In production, this would be replaced with durable storage and appropriate
transactional guarantees.

The code keeps the design simple and avoids adding features that are not required by the challenge,
such as idempotency, authentication, persistent storage, or circuit breaking.

## Security And Logging

The gateway never returns the full card number. Payment responses include only the last four digits.

The following values are treated as sensitive and excluded from logs and DTO `toString()` output:

- Full card number
- CVV
- Expiry month and year
- Bank authorization code

The application does not log request bodies or headers.

Logs contain operational metadata only, such as:

- Request method
- Request path
- HTTP status code
- Validation error count
- Payment id
- Amount and currency
- High-level bank failure reason

Handled client or dependency failures are logged at `warn` level. An invalid request sent from the
gateway to the bank is logged at `error` level because it indicates an internal integration issue.

Success-path business events are logged at `debug` level to avoid excessive production log volume in
a high-throughput payment system.

## Testing

### Automated Test Strategy

The test suite is organized by responsibility:

- Controller tests verify API contracts, validation behavior, JSON deserialization failures, and
  exception mapping
- Service tests verify payment status mapping, persistence decisions, and propagation of bank client
  failures
- Bank client tests verify the HTTP contract with the acquiring bank simulator
- Integration tests verify the real Spring wiring across controller, service, repository, and bank
  client, with only the external bank HTTP call stubbed

Run all automated tests with:

```bash
./gradlew test
```

### Manual Test Examples

Start the bank simulator and application first.

In one terminal:

```bash
docker-compose up
```

In a separate terminal:

```bash
./gradlew bootRun
```

Swagger UI is also available at `http://localhost:8090/swagger-ui/index.html` after the application
starts. The curl examples below can be used for manual smoke testing.

#### Authorized Payment

Cards ending in an odd digit are authorized by the bank simulator.

```bash
curl -i -X POST http://localhost:8090/api/payment \
  -H "Content-Type: application/json" \
  -d '{
    "card_number": "4591228761000177",
    "expiry_month": 6,
    "expiry_year": 2029,
    "currency": "USD",
    "amount": 1000,
    "cvv": "617"
  }'
```

Expected status:

```http
HTTP/1.1 201
```

Expected body shape:

```json
{
  "id": "<uuid>",
  "status": "Authorized",
  "currency": "USD",
  "amount": 1000,
  "card_number_last_four": "0177",
  "expiry_month": 6,
  "expiry_year": 2029
}
```

#### Declined Payment

Cards ending in an even non-zero digit are declined by the bank simulator.

```bash
curl -i -X POST http://localhost:8090/api/payment \
  -H "Content-Type: application/json" \
  -d '{
    "card_number": "4591228761000178",
    "expiry_month": 6,
    "expiry_year": 2029,
    "currency": "USD",
    "amount": 1000,
    "cvv": "617"
  }'
```

Expected status:

```http
HTTP/1.1 201
```

Expected body shape:

```json
{
  "id": "<uuid>",
  "status": "Declined",
  "currency": "USD",
  "amount": 1000,
  "card_number_last_four": "0178",
  "expiry_month": 6,
  "expiry_year": 2029
}
```

#### Retrieve Created Payment

Use the `id` returned from an authorized or declined payment response.

```bash
curl -i http://localhost:8090/api/payment/<id>
```

Expected status:

```http
HTTP/1.1 200
```

The response should match the stored payment.

#### Bank Unavailable

Cards ending in zero cause the bank simulator to return `503`.

```bash
curl -i -X POST http://localhost:8090/api/payment \
  -H "Content-Type: application/json" \
  -d '{
    "card_number": "4591228761000170",
    "expiry_month": 6,
    "expiry_year": 2029,
    "currency": "USD",
    "amount": 1000,
    "cvv": "617"
  }'
```

Expected status:

```http
HTTP/1.1 503
```

Expected body:

```json
{
  "message": "Bank API is currently unavailable"
}
```

Additional manual test cases for validation and error handling are available in
[MANUAL_TESTING.md](MANUAL_TESTING.md).

## Future Work And Production Considerations

This implementation intentionally focuses on the assignment requirements and avoids production
infrastructure that would distract from the core payment flow.

For a production payment gateway, I would consider:

- Idempotency keys for payment creation to prevent duplicate charges on client retries
- Durable encrypted storage instead of in-memory storage
- Merchant authentication and authorization
- Tokenization instead of handling raw card details internally
- Metrics and tracing for request volume, validation rejection rate, bank latency, authorization
  rate, decline rate, and bank failure rate
- Circuit breaking and retry policies around the acquiring bank dependency
- Stronger validation of unexpected successful bank responses
- Centralized log redaction and request correlation ids
- Luhn validation for card numbers if required by the product requirements

These are not implemented here because the exercise asks for a simple, maintainable API focused on
the functional requirements and explicitly allows in-memory storage.
