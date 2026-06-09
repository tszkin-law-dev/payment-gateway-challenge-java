package com.checkout.payment.gateway.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
import java.util.UUID;

@Getter
@Builder(toBuilder = true)
@ToString
public class BankResponse {

  private Boolean authorized;

  @JsonProperty("authorization_code")
  private UUID authorizationCode;
}