package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import lombok.Getter;

@Getter
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class ErrorResponse {

  private final PaymentStatus status;
  private final String message;
  private final List<String> errors;

  private ErrorResponse(PaymentStatus status, String message, List<String> errors) {
    this.status = status;
    this.message = message;
    this.errors = List.copyOf(errors);
  }

  public ErrorResponse(String message) {
    this(null, message, List.of());
  }

  public static ErrorResponse rejected(String message) {
    return new ErrorResponse(PaymentStatus.REJECTED, message, List.of());
  }

  public static ErrorResponse rejected(String message, List<String> errors) {
    return new ErrorResponse(PaymentStatus.REJECTED, message, errors);
  }
}
