package com.checkout.payment.gateway.exception;

import lombok.experimental.UtilityClass;

@UtilityClass
public class ErrorMessages {

  public static final String PAYMENT_NOT_FOUND = "Payment not found";
  public static final String INVALID_REQUEST_BODY = "Invalid request body";
  public static final String INVALID_PAYMENT_REQUEST = "Payment request validation failed";
  public static final String INVALID_BANK_REQUEST = "Invalid request to bank API";
  public static final String BANK_API_UNAVAILABLE = "Bank API is currently unavailable";
  public static final String BANK_API_UNREACHABLE = "Unable to reach bank API";

}
