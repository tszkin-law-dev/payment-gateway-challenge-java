package com.checkout.payment.gateway.exception;

public class InvalidBankRequestException extends RuntimeException {

  public InvalidBankRequestException(String message) {
    super(message);
  }
}
