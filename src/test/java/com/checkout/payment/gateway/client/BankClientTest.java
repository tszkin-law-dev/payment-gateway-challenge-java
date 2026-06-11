package com.checkout.payment.gateway.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.checkout.payment.gateway.exception.BankUnavailableException;
import com.checkout.payment.gateway.exception.ErrorMessages;
import com.checkout.payment.gateway.exception.InvalidBankRequestException;
import com.checkout.payment.gateway.model.BankResponse;
import com.checkout.payment.gateway.util.TestData;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

class BankClientTest {

  private static final String TEST_URL = "http://bank.test/payments";

  private MockRestServiceServer server;
  private BankClient bankClient;

  @BeforeEach
  void setUp() {
    RestTemplate restTemplate = new RestTemplate();
    server = MockRestServiceServer.createServer(restTemplate);
    bankClient = new BankClient(restTemplate, TEST_URL);
  }

  @Test
  void whenBankAuthorizesPaymentThenAuthorizedResponseIsReturned() {
    UUID authorizationCode = UUID.randomUUID();

    server.expect(once(), requestTo(TEST_URL)).andExpect(method(HttpMethod.POST))
        .andExpect(header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE))
        .andExpect(content().json("""
            {
              "card_number": "4591228761000177",
              "expiry_date": "06/2029",
              "currency": "USD",
              "amount": 1000,
              "cvv": "617"
            }
            """)).andRespond(withSuccess("""
            {
              "authorized": true,
              "authorization_code": "%s"
            }
            """.formatted(authorizationCode), MediaType.APPLICATION_JSON));

    BankResponse response = bankClient.processPayment(TestData.validPostPaymentRequest());

    assertThat(response.getAuthorized()).isTrue();
    assertThat(response.getAuthorizationCode()).isEqualTo(authorizationCode);
    server.verify();
  }

  @Test
  void whenBankDeclinesPaymentThenDeclinedResponseIsReturned() {
    server.expect(once(), requestTo(TEST_URL)).andExpect(method(HttpMethod.POST))
        .andRespond(withSuccess("""
            {
              "authorized": false,
              "authorization_code": ""
            }
            """, MediaType.APPLICATION_JSON));

    BankResponse response = bankClient.processPayment(TestData.validPostPaymentRequest());

    assertThat(response.getAuthorized()).isFalse();
    assertThat(response.getAuthorizationCode()).isNull();
    server.verify();
  }

  @Test
  void whenBankReturnsBadRequestThenInvalidBankRequestExceptionIsThrown() {
    server.expect(once(), requestTo(TEST_URL)).andExpect(method(HttpMethod.POST))
        .andRespond(withBadRequest());

    assertThatThrownBy(
        () -> bankClient.processPayment(TestData.validPostPaymentRequest())).isInstanceOf(
        InvalidBankRequestException.class).hasMessage(ErrorMessages.INVALID_BANK_REQUEST);

    server.verify();
  }

  @Test
  void whenBankReturnsServiceUnavailableThenBankUnavailableExceptionIsThrown() {
    server.expect(once(), requestTo(TEST_URL)).andExpect(method(HttpMethod.POST))
        .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

    assertThatThrownBy(
        () -> bankClient.processPayment(TestData.validPostPaymentRequest())).isInstanceOf(
        BankUnavailableException.class).hasMessage(ErrorMessages.BANK_API_UNAVAILABLE);

    server.verify();
  }

  @Test
  void whenBankCannotBeReachedThenBankUnavailableExceptionIsThrown() {
    RestTemplate restTemplate = mock(RestTemplate.class);
    BankClient bankClient = new BankClient(restTemplate, TEST_URL);
    when(restTemplate.postForEntity(eq(TEST_URL), any(HttpEntity.class),
        eq(BankResponse.class))).thenThrow(new ResourceAccessException("Connection error"));

    assertThatThrownBy(
        () -> bankClient.processPayment(TestData.validPostPaymentRequest())).isInstanceOf(
        BankUnavailableException.class).hasMessage(ErrorMessages.BANK_API_UNREACHABLE);
  }
}
