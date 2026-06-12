package com.checkout.payment.gateway.util;

import lombok.experimental.UtilityClass;

@UtilityClass
public class CardDetailsFormatter {

  public String formatExpiryDate(Integer expiryMonth, Integer expiryYear) {
    return String.format("%02d/%d", expiryMonth, expiryYear);
  }

  public String getLastFourDigits(String cardNumber) {
    return cardNumber.substring(cardNumber.length() - 4);
  }
}
