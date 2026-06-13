# Manual Testing

This document contains additional manual test cases for validation and error handling. Start the
bank simulator and application before running these examples.

In one terminal:

```bash
docker-compose up
# If your Docker installation uses Compose v2, use:
# docker compose up
```

In a separate terminal:

```bash
./gradlew bootRun
```

## Invalid Card Number

```bash
curl -i -X POST http://localhost:8090/api/payment \
  -H "Content-Type: application/json" \
  -d '{
    "card_number": "123abc",
    "expiry_month": 6,
    "expiry_year": 2029,
    "currency": "USD",
    "amount": 1000,
    "cvv": "617"
  }'
```

Expected status:

```http
HTTP/1.1 400
```

Expected body:

```json
{
  "status": "Rejected",
  "message": "Payment request validation failed",
  "errors": [
    "Card number must contain only between 14 and 19 digits"
  ]
}
```

## Expired Card

```bash
curl -i -X POST http://localhost:8090/api/payment \
  -H "Content-Type: application/json" \
  -d '{
    "card_number": "4591228761000177",
    "expiry_month": 1,
    "expiry_year": 2000,
    "currency": "USD",
    "amount": 1000,
    "cvv": "617"
  }'
```

Expected status:

```http
HTTP/1.1 400
```

Expected body:

```json
{
  "status": "Rejected",
  "message": "Payment request validation failed",
  "errors": [
    "Expiry date must not be in the past"
  ]
}
```

## Multiple Validation Errors

```bash
curl -i -X POST http://localhost:8090/api/payment \
  -H "Content-Type: application/json" \
  -d '{
    "card_number": "123abc",
    "expiry_month": 13,
    "expiry_year": 2000,
    "currency": "ABC",
    "amount": 0,
    "cvv": "12ab"
  }'
```

Expected status:

```http
HTTP/1.1 400
```

Expected body shape:

```json
{
  "status": "Rejected",
  "message": "Payment request validation failed",
  "errors": [
    "Card number must contain only between 14 and 19 digits",
    "Expiry month must be between 1 and 12",
    "CVV must be 3 or 4 digits",
    "Currency must be one of the following: GBP, USD, EUR",
    "Amount must be a positive integer"
  ]
}
```

Validation error order is not part of the API contract.

## Malformed JSON

```bash
curl -i -X POST http://localhost:8090/api/payment \
  -H "Content-Type: application/json" \
  -d '{
    "card_number": "4591228761000177",
  '
```

Expected status:

```http
HTTP/1.1 400
```

Expected body:

```json
{
  "status": "Rejected",
  "message": "Invalid request body"
}
```

## Wrong JSON Field Type

```bash
curl -i -X POST http://localhost:8090/api/payment \
  -H "Content-Type: application/json" \
  -d '{
    "amount": "one"
  }'
```

Expected status:

```http
HTTP/1.1 400
```

Expected body:

```json
{
  "status": "Rejected",
  "message": "Invalid request body"
}
```

## Empty Request Body

```bash
curl -i -X POST http://localhost:8090/api/payment \
  -H "Content-Type: application/json"
```

Expected status:

```http
HTTP/1.1 400
```

Expected body:

```json
{
  "status": "Rejected",
  "message": "Invalid request body"
}
```

## Payment Not Found

```bash
curl -i http://localhost:8090/api/payment/00000000-0000-0000-0000-000000000000
```

Expected status:

```http
HTTP/1.1 404
```

Expected body:

```json
{
  "message": "Payment not found"
}
```

## Invalid Payment Id Format

```bash
curl -i http://localhost:8090/api/payment/not-a-uuid
```

Expected status:

```http
HTTP/1.1 400
```

Expected body:

```json
{
  "message": "Invalid type for parameter 'id'. Expected type: UUID."
}
```
