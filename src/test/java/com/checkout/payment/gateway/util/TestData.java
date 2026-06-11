package com.checkout.payment.gateway.util;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.model.BankResponse;
import com.checkout.payment.gateway.model.PaymentResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import java.util.UUID;
import lombok.experimental.UtilityClass;

@UtilityClass
public class TestData {

  public static final String VALID_CARD_NUMBER = "4591228761000177";
  public static final String VALID_CVV = "617";
  public static final Integer VALID_EXPIRY_MONTH = 6;
  public static final Integer VALID_EXPIRY_YEAR = 2029;
  public static final String VALID_CURRENCY = "USD";
  public static final Integer VALID_AMOUNT = 1000;
  public static final UUID VALID_PAYMENT_ID = UUID.randomUUID();
  public static final UUID AUTHORIZATION_CODE = UUID.randomUUID();

  public PaymentResponse validPaymentResponse() {
    return PaymentResponse.builder()
        .id(VALID_PAYMENT_ID)
        .status(PaymentStatus.AUTHORIZED.getName())
        .cardNumberLastFour(VALID_CARD_NUMBER.substring(VALID_CARD_NUMBER.length() - 4))
        .expiryMonth(VALID_EXPIRY_MONTH)
        .expiryYear(VALID_EXPIRY_YEAR)
        .currency(VALID_CURRENCY)
        .amount(VALID_AMOUNT)
        .build();
  }

  public PostPaymentRequest validPostPaymentRequest() {
    return PostPaymentRequest.builder()
        .cardNumber(VALID_CARD_NUMBER)
        .cvv(VALID_CVV)
        .expiryMonth(VALID_EXPIRY_MONTH)
        .expiryYear(VALID_EXPIRY_YEAR)
        .currency(VALID_CURRENCY)
        .amount(VALID_AMOUNT)
        .build();
  }

  public PostPaymentRequest missingCardNumberPostPaymentRequest() {
    return validPostPaymentRequest().toBuilder()
        .cardNumber(null)
        .build();
  }

  public PostPaymentRequest invalidCardNumberPostPaymentRequest() {
    return validPostPaymentRequest().toBuilder()
        .cardNumber("123456789abcde")
        .build();
  }

  public PostPaymentRequest missingCvvPostPaymentRequest() {
    return validPostPaymentRequest().toBuilder()
        .cvv(null)
        .build();
  }

  public PostPaymentRequest invalidCvvPostPaymentRequest() {
    return validPostPaymentRequest().toBuilder()
        .cvv("12ab")
        .build();
  }

  public PostPaymentRequest missingExpiryMonthPostPaymentRequest() {
    return validPostPaymentRequest().toBuilder()
        .expiryMonth(null)
        .build();
  }

  public PostPaymentRequest invalidExpiryMonthPostPaymentRequest() {
    return validPostPaymentRequest().toBuilder()
        .expiryMonth(13)
        .build();
  }

  public PostPaymentRequest missingExpiryYearPostPaymentRequest() {
    return validPostPaymentRequest().toBuilder()
        .expiryYear(null)
        .build();
  }

  public PostPaymentRequest invalidExpiryYearPostPaymentRequest() {
    return validPostPaymentRequest().toBuilder()
        .expiryYear(1999)
        .build();
  }

  public PostPaymentRequest invalidExpiryDatePostPaymentRequest() {
    return validPostPaymentRequest().toBuilder()
        .expiryMonth(1)
        .expiryYear(2000)
        .build();
  }

  public PostPaymentRequest missingCurrencyPostPaymentRequest() {
    return validPostPaymentRequest().toBuilder()
        .currency(null)
        .build();
  }

  public PostPaymentRequest invalidCurrencyPostPaymentRequest() {
    return validPostPaymentRequest().toBuilder()
        .currency("ABC")
        .build();
  }

  public PostPaymentRequest missingAmountPostPaymentRequest() {
    return validPostPaymentRequest().toBuilder()
        .amount(null)
        .build();
  }

  public PostPaymentRequest invalidAmountPostPaymentRequest() {
    return validPostPaymentRequest().toBuilder()
        .amount(0)
        .build();
  }

  public PostPaymentRequest multipleValidationErrorsPostPaymentRequest() {
    return validPostPaymentRequest().toBuilder()
        .cardNumber("123abc")
        .cvv("12ab")
        .expiryMonth(13)
        .expiryYear(2000)
        .currency("ABC")
        .amount(0)
        .build();
  }

  public BankResponse authorizedBankResponse() {
    return BankResponse.builder()
        .authorized(true)
        .authorizationCode(AUTHORIZATION_CODE)
        .build();
  }

  public BankResponse declinedBankResponse() {
    return BankResponse.builder()
        .authorized(false)
        .build();
  }

}
