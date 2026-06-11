package com.checkout.payment.gateway.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
import lombok.extern.jackson.Jacksonized;

@Getter
@Builder(toBuilder = true)
@Jacksonized
@ToString(exclude = {"authorizationCode"})
public class BankResponse {

  private Boolean authorized;

  @JsonProperty("authorization_code")
  private UUID authorizationCode;
}