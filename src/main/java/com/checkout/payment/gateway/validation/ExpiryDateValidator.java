package com.checkout.payment.gateway.validation;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import jakarta.validation.ConstraintValidator;
import java.time.YearMonth;

public class ExpiryDateValidator implements
    ConstraintValidator<ValidExpiryDate, PostPaymentRequest> {

  @Override
  public boolean isValid(PostPaymentRequest request,
      jakarta.validation.ConstraintValidatorContext context) {
    if (request == null) {
      return true;
    }

    Integer expiryMonth = request.getExpiryMonth();
    Integer expiryYear = request.getExpiryYear();

    if (expiryMonth == null || expiryYear == null) {
      return true;
    }

    if (expiryMonth < 1 || expiryMonth > 12) {
      return true;
    }

    if (expiryYear < 2000 || expiryYear > 2099) {
      return true;
    }

    YearMonth expiry = YearMonth.of(request.getExpiryYear(), request.getExpiryMonth());

    return !expiry.isBefore(YearMonth.now());
  }
}
