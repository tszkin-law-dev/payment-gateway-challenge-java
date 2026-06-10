package com.checkout.payment.gateway.client;

import com.checkout.payment.gateway.exception.BankUnavailableException;
import com.checkout.payment.gateway.exception.InvalidBankRequestException;
import com.checkout.payment.gateway.model.BankRequest;
import com.checkout.payment.gateway.model.BankResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@Component
public class BankClient {

  private final RestTemplate restTemplate;
  private final String bankApiUrl;

  public BankClient(RestTemplate restTemplate, @Value("${bank.api.url}") String bankApiUrl) {
    this.restTemplate = restTemplate;
    this.bankApiUrl = bankApiUrl;
  }

  public BankResponse processPayment(PostPaymentRequest request) {
    BankRequest bankRequest = BankRequest.builder()
        .cardNumber(request.getCardNumber())
        .expiryDate(String.format("%02d/%d", request.getExpiryMonth(), request.getExpiryYear()))
        .currency(request.getCurrency())
        .amount(request.getAmount())
        .cvv(request.getCvv())
        .build();

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    HttpEntity<BankRequest> entity = new HttpEntity<>(bankRequest, headers);

    try {
      ResponseEntity<BankResponse> response = restTemplate.postForEntity(bankApiUrl, entity,
          BankResponse.class);
      return response.getBody();
    } catch (HttpClientErrorException.BadRequest e) {
      throw new InvalidBankRequestException("Invalid request to bank API");
    } catch (HttpServerErrorException.ServiceUnavailable e) {
      throw new BankUnavailableException("Bank API is currently unavailable");
    } catch (ResourceAccessException e) {
      throw new BankUnavailableException("Unable to reach bank API");
    }
  }
}
