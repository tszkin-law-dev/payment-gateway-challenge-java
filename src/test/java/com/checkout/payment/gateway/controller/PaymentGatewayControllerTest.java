package com.checkout.payment.gateway.controller;


import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.BankUnavailableException;
import com.checkout.payment.gateway.exception.ErrorMessages;
import com.checkout.payment.gateway.exception.InvalidBankRequestException;
import com.checkout.payment.gateway.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.model.PaymentResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.service.PaymentGatewayService;
import com.checkout.payment.gateway.util.TestData;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.YearMonth;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PaymentGatewayController.class)
class PaymentGatewayControllerTest {

  private static final String BASE_URL = "/api/payment";

  @Autowired
  private MockMvc mvc;
  @Autowired
  private ObjectMapper objectMapper;
  @MockBean
  private PaymentGatewayService paymentGatewayService;

  @Nested
  @DisplayName("GET /api/payment/{id}")
  class GetPaymentEventById {

    @Test
    void whenPaymentIdExistThen200AndPaymentReturned() throws Exception {
      PaymentResponse expected = TestData.validPaymentResponse();

      when(paymentGatewayService.getPaymentById(expected.getId())).thenReturn(expected);

      mvc.perform(get(BASE_URL + "/" + expected.getId())).andExpect(status().isOk())
          .andExpect(jsonPath("$.id").value(expected.getId().toString()))
          .andExpect(jsonPath("$.status").value(expected.getStatus().getName()))
          .andExpect(jsonPath("$.card_number_last_four").value(expected.getCardNumberLastFour()))
          .andExpect(jsonPath("$.expiry_month").value(expected.getExpiryMonth()))
          .andExpect(jsonPath("$.expiry_year").value(expected.getExpiryYear()))
          .andExpect(jsonPath("$.currency").value(expected.getCurrency()))
          .andExpect(jsonPath("$.amount").value(expected.getAmount()));

      verify(paymentGatewayService).getPaymentById(expected.getId());
    }

    @Test
    void whenPaymentIdDoesNotExistThen404() throws Exception {
      UUID nonExistingId = UUID.randomUUID();

      when(paymentGatewayService.getPaymentById(nonExistingId)).thenThrow(
          new PaymentNotFoundException());

      mvc.perform(get(BASE_URL + "/" + nonExistingId)).andExpect(status().isNotFound())
          .andExpect(jsonPath("$.status").doesNotExist())
          .andExpect(jsonPath("$.message").value(ErrorMessages.PAYMENT_NOT_FOUND))
          .andExpect(jsonPath("$.errors").doesNotExist());

      verify(paymentGatewayService).getPaymentById(nonExistingId);
    }

    @Test
    void whenPaymentIdInvalidThen400AndServiceNotCalled() throws Exception {
      mvc.perform(get(BASE_URL + "/invalid-uuid")).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").doesNotExist())
          .andExpect(
              jsonPath("$.message").value("Invalid type for parameter 'id'. Expected type: UUID."))
          .andExpect(jsonPath("$.errors").doesNotExist());

      verify(paymentGatewayService, never()).getPaymentById(any());
    }
  }

  @Nested
  @DisplayName("POST /api/payment")
  class PostPayment {

    @Test
    void whenPaymentRequestValidThen201AndPaymentReturned() throws Exception {
      PostPaymentRequest req = TestData.validPostPaymentRequest();
      PaymentResponse expected = TestData.validPaymentResponse();

      when(paymentGatewayService.processPayment(any())).thenReturn(expected);

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isCreated())
          .andExpect(jsonPath("$.id").value(expected.getId().toString()))
          .andExpect(jsonPath("$.status").value(expected.getStatus().getName()))
          .andExpect(jsonPath("$.card_number_last_four").value(expected.getCardNumberLastFour()))
          .andExpect(jsonPath("$.expiry_month").value(expected.getExpiryMonth()))
          .andExpect(jsonPath("$.expiry_year").value(expected.getExpiryYear()))
          .andExpect(jsonPath("$.currency").value(expected.getCurrency()))
          .andExpect(jsonPath("$.amount").value(expected.getAmount()));

      verify(paymentGatewayService).processPayment(any());
    }

    @Test
    void whenExpiryDateIsCurrentMonthThenRequestIsAccepted() throws Exception {
      PostPaymentRequest req = TestData.validPostPaymentRequest().toBuilder()
          .expiryMonth(YearMonth.now().getMonthValue()).expiryYear(YearMonth.now().getYear())
          .build();

      PaymentResponse expected = TestData.validPaymentResponse().toBuilder()
          .expiryMonth(req.getExpiryMonth()).expiryYear(req.getExpiryYear()).build();

      when(paymentGatewayService.processPayment(any())).thenReturn(expected);

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isCreated())
          .andExpect(jsonPath("$.id").value(expected.getId().toString()))
          .andExpect(jsonPath("$.status").value(expected.getStatus().getName()))
          .andExpect(jsonPath("$.card_number_last_four").value(expected.getCardNumberLastFour()))
          .andExpect(jsonPath("$.expiry_month").value(req.getExpiryMonth()))
          .andExpect(jsonPath("$.expiry_year").value(req.getExpiryYear()))
          .andExpect(jsonPath("$.currency").value(expected.getCurrency()))
          .andExpect(jsonPath("$.amount").value(expected.getAmount()));

      verify(paymentGatewayService).processPayment(any());
    }

    @Test
    void whenRequestBodyIsEmptyThen400AndServiceNotCalled() throws Exception {
      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_REQUEST_BODY))
          .andExpect(jsonPath("$.errors").doesNotExist());

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenRequestBodyMalformedJsonThen400AndServiceNotCalled() throws Exception {
      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON).content("""
              {
                "card_number": "4591228761000177",
              """)).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_REQUEST_BODY))
          .andExpect(jsonPath("$.errors").doesNotExist());

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenRequestBodyHasWrongFieldTypeThen400AndServiceNotCalled() throws Exception {
      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON).content("""
              {
                "amount": "one"
              }
              """)).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_REQUEST_BODY))
          .andExpect(jsonPath("$.errors").doesNotExist());

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenMissingCardNumberThen400AndServiceNotCalled() throws Exception {
      PostPaymentRequest req = TestData.missingCardNumberPostPaymentRequest();

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_PAYMENT_REQUEST))
          .andExpect(jsonPath("$.errors", hasSize(1)))
          .andExpect(jsonPath("$.errors", hasItem("Card number is required")));

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenInvalidCardNumberThen400AndServiceNotCalled() throws Exception {
      PostPaymentRequest req = TestData.invalidCardNumberPostPaymentRequest();

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_PAYMENT_REQUEST))
          .andExpect(jsonPath("$.errors", hasSize(1)))
          .andExpect(
              jsonPath("$.errors",
                  hasItem("Card number must contain only between 14 and 19 digits")));

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenMissingCvvThen400AndServiceNotCalled() throws Exception {
      PostPaymentRequest req = TestData.missingCvvPostPaymentRequest();

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_PAYMENT_REQUEST))
          .andExpect(jsonPath("$.errors", hasSize(1)))
          .andExpect(jsonPath("$.errors", hasItem("CVV is required")));

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenInvalidCvvThen400AndServiceNotCalled() throws Exception {
      PostPaymentRequest req = TestData.invalidCvvPostPaymentRequest();

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_PAYMENT_REQUEST))
          .andExpect(jsonPath("$.errors", hasSize(1)))
          .andExpect(jsonPath("$.errors", hasItem("CVV must be 3 or 4 digits")));

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenMissingExpiryMonthThen400AndServiceNotCalled() throws Exception {
      PostPaymentRequest req = TestData.missingExpiryMonthPostPaymentRequest();

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_PAYMENT_REQUEST))
          .andExpect(jsonPath("$.errors", hasSize(1)))
          .andExpect(jsonPath("$.errors", hasItem("Expiry month is required")));

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenInvalidExpiryMonthThen400AndServiceNotCalled() throws Exception {
      PostPaymentRequest req = TestData.invalidExpiryMonthPostPaymentRequest();

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_PAYMENT_REQUEST))
          .andExpect(jsonPath("$.errors", hasSize(1)))
          .andExpect(jsonPath("$.errors", hasItem("Expiry month must be between 1 and 12")));

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenMissingExpiryYearThen400AndServiceNotCalled() throws Exception {
      PostPaymentRequest req = TestData.missingExpiryYearPostPaymentRequest();

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_PAYMENT_REQUEST))
          .andExpect(jsonPath("$.errors", hasSize(1)))
          .andExpect(jsonPath("$.errors", hasItem("Expiry year is required")));

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenInvalidExpiryYearThen400AndServiceNotCalled() throws Exception {
      PostPaymentRequest req = TestData.invalidExpiryYearPostPaymentRequest();

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_PAYMENT_REQUEST))
          .andExpect(jsonPath("$.errors", hasSize(1)))
          .andExpect(jsonPath("$.errors", hasItem("Expiry year must be between 2000 and 2099")));

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenExpiryInPastThen400AndServiceNotCalled() throws Exception {
      PostPaymentRequest req = TestData.invalidExpiryDatePostPaymentRequest();

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_PAYMENT_REQUEST))
          .andExpect(jsonPath("$.errors", hasSize(1)))
          .andExpect(jsonPath("$.errors", hasItem("Expiry date must not be in the past")));

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenMissingCurrencyThen400AndServiceNotCalled() throws Exception {
      PostPaymentRequest req = TestData.missingCurrencyPostPaymentRequest();

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_PAYMENT_REQUEST))
          .andExpect(jsonPath("$.errors", hasSize(1)))
          .andExpect(jsonPath("$.errors", hasItem("Currency is required")));

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenInvalidCurrencyThen400AndServiceNotCalled() throws Exception {
      PostPaymentRequest req = TestData.invalidCurrencyPostPaymentRequest();

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_PAYMENT_REQUEST))
          .andExpect(jsonPath("$.errors", hasSize(1)))
          .andExpect(jsonPath("$.errors", hasItem(
              "Currency must be one of the following: GBP, USD, EUR")));

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenMissingAmountThen400AndServiceNotCalled() throws Exception {
      PostPaymentRequest req = TestData.missingAmountPostPaymentRequest();

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_PAYMENT_REQUEST))
          .andExpect(jsonPath("$.errors", hasSize(1)))
          .andExpect(jsonPath("$.errors", hasItem("Amount is required")));

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenInvalidAmountThen400AndServiceNotCalled() throws Exception {
      PostPaymentRequest req = TestData.invalidAmountPostPaymentRequest();

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_PAYMENT_REQUEST))
          .andExpect(jsonPath("$.errors", hasSize(1)))
          .andExpect(jsonPath("$.errors", hasItem("Amount must be a positive integer")));

      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenMultipleValidationErrorsThen400AndAllErrorMessagesReturned() throws Exception {
      PostPaymentRequest req = TestData.multipleValidationErrorsPostPaymentRequest();

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_PAYMENT_REQUEST))
          .andExpect(jsonPath("$.errors", hasSize(5)))
          .andExpect(jsonPath("$.errors",
              hasItem("Card number must contain only between 14 and 19 digits")))
          .andExpect(jsonPath("$.errors", hasItem("Expiry month must be between 1 and 12")))
          .andExpect(
              jsonPath("$.errors", hasItem("Currency must be one of the following: GBP, USD, EUR")))
          .andExpect(jsonPath("$.errors", hasItem("CVV must be 3 or 4 digits")))
          .andExpect(jsonPath("$.errors", hasItem("Amount must be a positive integer")));
      verify(paymentGatewayService, never()).processPayment(any());
    }

    @Test
    void whenServiceThrowsInvalidBankRequestExceptionThen500AndErrorMessageReturned()
        throws Exception {
      PostPaymentRequest req = TestData.validPostPaymentRequest();

      when(paymentGatewayService.processPayment(any())).thenThrow(
          new InvalidBankRequestException());

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req)))
          .andExpect(status().isInternalServerError())
          .andExpect(jsonPath("$.status").doesNotExist())
          .andExpect(jsonPath("$.message").value(ErrorMessages.INVALID_BANK_REQUEST))
          .andExpect(jsonPath("$.errors").doesNotExist());

      verify(paymentGatewayService).processPayment(any());
    }

    @Test
    void whenServiceThrowsBankUnavailableExceptionThen503AndErrorMessageReturned()
        throws Exception {
      PostPaymentRequest req = TestData.validPostPaymentRequest();

      when(paymentGatewayService.processPayment(any())).thenThrow(
          BankUnavailableException.serviceUnavailable());

      mvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(req))).andExpect(status().isServiceUnavailable())
          .andExpect(jsonPath("$.status").doesNotExist())
          .andExpect(jsonPath("$.message").value(ErrorMessages.BANK_API_UNAVAILABLE))
          .andExpect(jsonPath("$.errors").doesNotExist());

      verify(paymentGatewayService).processPayment(any());
    }
  }
}
