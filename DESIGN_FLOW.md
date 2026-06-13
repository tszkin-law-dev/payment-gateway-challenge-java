# Design Flow

This document expands on the high-level architecture diagram in the README. It shows how payment
creation, payment retrieval, bank integration, persistence, and centralized exception handling
interact at runtime.

```mermaid
sequenceDiagram
  participant Client as Merchant/API Client
  participant Controller as PaymentGatewayController
  participant Service as PaymentGatewayService
  participant BankClient as BankClient
  participant Bank as Bank Simulator
  participant Repository as PaymentsRepository
  participant Handler as CommonExceptionHandler

  Client->>Controller: POST /api/payment<br/>PostPaymentRequest
  Controller->>Controller: Deserialize and validate request body

  alt Validation or deserialization fails
    Controller-->>Handler: MethodArgumentNotValidException<br/>or HttpMessageNotReadableException
    Handler-->>Client: 400 Rejected ErrorResponse
  else Request is valid
    Controller->>Service: processPayment(request)
    Service->>BankClient: processPayment(request)
    BankClient->>Bank: POST /payments<br/>BankRequest

    alt Bank authorizes or declines
      Bank-->>BankClient: 200 BankResponse<br/>authorized true or false
      BankClient-->>Service: BankResponse
      Service->>Repository: add(paymentResponse)
      Repository-->>Service: Stored payment
      Service-->>Controller: PaymentResponse
      Controller-->>Client: 201 PaymentResponse<br/>Authorized or Declined
    else Bank returns 400
      Bank-->>BankClient: 400 Bad Request
      BankClient--xService: throw InvalidBankRequestException
      Service--xController: exception bubbles up
      Controller-->>Handler: map exception
      Handler-->>Client: 500 ErrorResponse
    else Bank returns 503 or cannot be reached
      Bank-->>BankClient: 503 Service Unavailable<br/>or connection failure
      BankClient--xService: throw BankUnavailableException
      Service--xController: exception bubbles up
      Controller-->>Handler: map exception
      Handler-->>Client: 503 ErrorResponse
    end
  end

  Client->>Controller: GET /api/payment/{id}
  Controller->>Service: getPaymentById(id)
  Service->>Repository: get(id)

  alt Payment exists
    Repository-->>Service: PaymentResponse
    Service-->>Controller: PaymentResponse
    Controller-->>Client: 200 PaymentResponse
  else Payment does not exist
    Repository-->>Service: Empty result
    Service--xController: throw PaymentNotFoundException
    Controller-->>Handler: map exception
    Handler-->>Client: 404 ErrorResponse
  end

  Client->>Controller: GET /api/payment/{invalid-id}
  Controller-->>Handler: MethodArgumentTypeMismatchException
  Handler-->>Client: 400 ErrorResponse
```

The main design choice is that the controller, service, and bank client focus on their primary
responsibilities. Validation, domain, and bank integration exceptions bubble up to
`CommonExceptionHandler`, which maps them into consistent API error responses.
