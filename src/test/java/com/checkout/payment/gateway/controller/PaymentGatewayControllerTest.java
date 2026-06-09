package com.checkout.payment.gateway.controller;


import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.checkout.payment.gateway.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.model.PaymentResponse;
import com.checkout.payment.gateway.service.PaymentGatewayService;
import com.checkout.payment.gateway.util.TestData;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@WebMvcTest(PaymentGatewayController.class)
class PaymentGatewayControllerTest {

  @Autowired
  private MockMvc mvc;
  @MockBean
  private PaymentGatewayService paymentGatewayService;

  @Nested
  @DisplayName("GET /payment/{id}")
  class GetPaymentById {

    @Test
    void whenPaymentWithIdExistThenCorrectPaymentIsReturned() throws Exception {
      PaymentResponse expected = TestData.validPaymentResponse();

      when(paymentGatewayService.getPaymentById(expected.getId())).thenReturn(expected);

      mvc.perform(MockMvcRequestBuilders.get("/payment/" + expected.getId()))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.status").value(expected.getStatus().getName()))
          .andExpect(jsonPath("$.cardNumberLastFour").value(expected.getCardNumberLastFour()))
          .andExpect(jsonPath("$.expiryMonth").value(expected.getExpiryMonth()))
          .andExpect(jsonPath("$.expiryYear").value(expected.getExpiryYear()))
          .andExpect(jsonPath("$.currency").value(expected.getCurrency()))
          .andExpect(jsonPath("$.amount").value(expected.getAmount()));
    }

    @Test
    void whenGetPaymentWithIdDoesNotExistThen404IsReturned() throws Exception {
      UUID nonExistingId = UUID.randomUUID();

      when(paymentGatewayService.getPaymentById(nonExistingId)).thenThrow(
          new PaymentNotFoundException("Payment not found"));

      mvc.perform(MockMvcRequestBuilders.get("/payment/" + nonExistingId))
          .andExpect(status().isNotFound())
          .andExpect(jsonPath("$.message").value("Payment not found"));
    }

    @Test
    void whenGetPaymentWithInvalidIdThen400IsReturned() throws Exception {
      mvc.perform(MockMvcRequestBuilders.get("/payment/invalid-uuid"))
          .andExpect(status().isBadRequest())
          .andExpect(
              jsonPath("$.message").value("Invalid type for parameter 'id'. Expected type: UUID."));
    }
  }
}
