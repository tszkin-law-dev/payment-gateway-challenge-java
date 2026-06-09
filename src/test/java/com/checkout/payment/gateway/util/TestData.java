package com.checkout.payment.gateway.util;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.model.PaymentResponse;
import lombok.experimental.UtilityClass;
import java.util.UUID;

@UtilityClass
public class TestData {

  public static final String VALID_CARD_NUMBER = "4591228761000177";
  public static final String VALID_CVV = "617";
  public static final Integer VALID_EXPIRY_MONTH = 6;
  public static final Integer VALID_EXPIRY_YEAR = 29;
  public static final String VALID_CURRENCY = "USD";
  public static final Integer VALID_AMOUNT = 1000;
  public static final UUID VALID_PAYMENT_ID = UUID.randomUUID();

  public PaymentResponse validPaymentResponse() {
    return PaymentResponse.builder()
        .id(VALID_PAYMENT_ID)
        .status(PaymentStatus.AUTHORIZED)
        .cardNumberLastFour(VALID_CARD_NUMBER.substring(VALID_CARD_NUMBER.length() - 4))
        .expiryMonth(VALID_EXPIRY_MONTH)
        .expiryYear(VALID_EXPIRY_YEAR)
        .currency(VALID_CURRENCY)
        .amount(VALID_AMOUNT)
        .build();
  }

}
