package com.checkout.payment.gateway.exception;

public class PaymentNotFoundException extends RuntimeException {

  private static final String DEFAULT_MESSAGE = ErrorMessages.PAYMENT_NOT_FOUND;

  public PaymentNotFoundException() {
    super(DEFAULT_MESSAGE);
  }
}
