package com.checkout.payment.gateway.integration;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.model.PaymentResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.util.CardDetailsFormatter;
import com.checkout.payment.gateway.util.TestData;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.client.RestTemplate;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
class PaymentGatewayIntegrationTest {

  private static final String BASE_URL = "/api/payment";

  @Autowired
  private MockMvc mvc;

  @Autowired
  private ObjectMapper objectMapper;

  @Autowired
  private RestTemplate restTemplate;

  @Value("${bank.api.url}")
  private String bankApiUrl;

  private MockRestServiceServer server;

  @BeforeEach
  void setup() {
    server = MockRestServiceServer.createServer(restTemplate);
  }

  @Test
  void whenPaymentIsAuthorizedThenItCanBeRetrieved() throws Exception {
    PostPaymentRequest request = TestData.validPostPaymentRequest();

    server.expect(once(), requestTo(bankApiUrl)).andExpect(method(HttpMethod.POST))
        .andRespond(withSuccess("""
            {
              "authorized": true,
              "authorization_code": "%s"
            }
            """.formatted(UUID.randomUUID()), MediaType.APPLICATION_JSON));

    MvcResult postResult = mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request))).andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(matchesPattern(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")))
        .andExpect(jsonPath("$.status").value(PaymentStatus.AUTHORIZED.getName())).andExpect(
            jsonPath("$.card_number_last_four").value(
                CardDetailsFormatter.getLastFourDigits(request.getCardNumber())))
        .andExpect(jsonPath("$.expiry_month").value(request.getExpiryMonth()))
        .andExpect(jsonPath("$.expiry_year").value(request.getExpiryYear()))
        .andExpect(jsonPath("$.currency").value(request.getCurrency()))
        .andExpect(jsonPath("$.amount").value(request.getAmount())).andReturn();

    String responseBody = postResult.getResponse().getContentAsString();
    PaymentResponse postPaymentResponse = objectMapper.readValue(responseBody,
        PaymentResponse.class);

    mvc.perform(get(BASE_URL + "/" + postPaymentResponse.getId())).andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(postPaymentResponse.getId().toString()))
        .andExpect(jsonPath("$.status").value(postPaymentResponse.getStatus().getName())).andExpect(
            jsonPath("$.card_number_last_four").value(postPaymentResponse.getCardNumberLastFour()))
        .andExpect(jsonPath("$.expiry_month").value(postPaymentResponse.getExpiryMonth()))
        .andExpect(jsonPath("$.expiry_year").value(postPaymentResponse.getExpiryYear()))
        .andExpect(jsonPath("$.currency").value(postPaymentResponse.getCurrency()))
        .andExpect(jsonPath("$.amount").value(postPaymentResponse.getAmount()));

    server.verify();
  }

  @Test
  void whenPaymentIsDeclinedItCanStillBeRetrieved() throws Exception {
    PostPaymentRequest request = TestData.validPostPaymentRequest();

    server.expect(once(), requestTo(bankApiUrl)).andExpect(method(HttpMethod.POST))
        .andRespond(withSuccess("""
            {
              "authorized": false,
              "authorization_code": ""
            }
            """, MediaType.APPLICATION_JSON));

    MvcResult postResult = mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request))).andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(matchesPattern(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")))
        .andExpect(jsonPath("$.status").value(PaymentStatus.DECLINED.getName())).andExpect(
            jsonPath("$.card_number_last_four").value(
                CardDetailsFormatter.getLastFourDigits(request.getCardNumber())))
        .andExpect(jsonPath("$.expiry_month").value(request.getExpiryMonth()))
        .andExpect(jsonPath("$.expiry_year").value(request.getExpiryYear()))
        .andExpect(jsonPath("$.currency").value(request.getCurrency()))
        .andExpect(jsonPath("$.amount").value(request.getAmount())).andReturn();

    String responseBody = postResult.getResponse().getContentAsString();
    PaymentResponse postPaymentResponse = objectMapper.readValue(responseBody,
        PaymentResponse.class);

    mvc.perform(get(BASE_URL + "/" + postPaymentResponse.getId())).andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(postPaymentResponse.getId().toString()))
        .andExpect(jsonPath("$.status").value(postPaymentResponse.getStatus().getName())).andExpect(
            jsonPath("$.card_number_last_four").value(postPaymentResponse.getCardNumberLastFour()))
        .andExpect(jsonPath("$.expiry_month").value(postPaymentResponse.getExpiryMonth()))
        .andExpect(jsonPath("$.expiry_year").value(postPaymentResponse.getExpiryYear()))
        .andExpect(jsonPath("$.currency").value(postPaymentResponse.getCurrency()))
        .andExpect(jsonPath("$.amount").value(postPaymentResponse.getAmount()));

    server.verify();
  }
}
