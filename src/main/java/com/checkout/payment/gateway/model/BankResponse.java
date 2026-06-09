package com.checkout.payment.gateway.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

@Getter
@Builder(toBuilder = true)
@ToString
public class BankResponse {

  private Boolean authorized;

  @JsonProperty("authorization_code")
  private String authorizationCode;
}