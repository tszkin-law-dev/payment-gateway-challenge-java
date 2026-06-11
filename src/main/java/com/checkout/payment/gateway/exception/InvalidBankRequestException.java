package com.checkout.payment.gateway.exception;

public class InvalidBankRequestException extends RuntimeException {

  private static final String DEFAULT_MESSAGE = ErrorMessages.INVALID_BANK_REQUEST;

  public InvalidBankRequestException() {
    super(DEFAULT_MESSAGE);
  }
}
