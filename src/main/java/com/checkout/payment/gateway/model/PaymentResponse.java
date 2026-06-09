package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.enums.PaymentStatus;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
import java.util.UUID;

@Getter
@Builder(toBuilder = true)
@ToString
public class PaymentResponse {

  private UUID id;
  private PaymentStatus status;
  private String cardNumberLastFour;
  private Integer expiryMonth;
  private Integer expiryYear;
  private String currency;
  private Integer amount;
}
