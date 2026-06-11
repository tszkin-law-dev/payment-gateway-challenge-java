package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;

@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

  private final PaymentStatus status;
  private final String message;

  private ErrorResponse(PaymentStatus status, String message) {
    this.status = status;
    this.message = message;
  }

  public ErrorResponse(String message) {
    this.status = null;
    this.message = message;
  }

  public static ErrorResponse rejected(String message) {
    return new ErrorResponse(PaymentStatus.REJECTED, message);
  }
}
