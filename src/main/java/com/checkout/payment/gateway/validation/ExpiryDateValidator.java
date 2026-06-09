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

    int expiryMonth = request.getExpiryMonth();
    int expiryYear = request.getExpiryYear();

    if (expiryMonth == 0 || expiryYear == 0) {
      return true;
    }

    if (expiryMonth < 1 || expiryMonth > 12) {
      return true;
    }

    YearMonth expiry = YearMonth.of(request.getExpiryYear(), request.getExpiryMonth());

    return expiry.isAfter(YearMonth.now());
  }
}
