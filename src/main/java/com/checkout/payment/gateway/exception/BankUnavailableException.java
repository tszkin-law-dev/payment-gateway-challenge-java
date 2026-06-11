package com.checkout.payment.gateway.exception;

public class BankUnavailableException extends RuntimeException {

  private static final String SERVICE_UNAVAILABLE_MESSAGE = ErrorMessages.BANK_API_UNAVAILABLE;
  private static final String UNREACHABLE_MESSAGE = ErrorMessages.BANK_API_UNREACHABLE;

  private BankUnavailableException(String message) {
    super(message);
  }

  public static BankUnavailableException serviceUnavailable() {
    return new BankUnavailableException(SERVICE_UNAVAILABLE_MESSAGE);
  }

  public static BankUnavailableException unreachable() {
    return new BankUnavailableException(UNREACHABLE_MESSAGE);
  }
}
