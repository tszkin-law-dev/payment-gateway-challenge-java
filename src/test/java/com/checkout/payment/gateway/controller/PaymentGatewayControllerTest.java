package com.checkout.payment.gateway.controller;


import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.model.PaymentResponse;
import com.checkout.payment.gateway.service.PaymentGatewayService;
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
      PaymentResponse payment = new PaymentResponse();
      payment.setId(UUID.randomUUID());
      payment.setAmount(10);
      payment.setCurrency("USD");
      payment.setStatus(PaymentStatus.AUTHORIZED);
      payment.setExpiryMonth(12);
      payment.setExpiryYear(2024);
      payment.setCardNumberLastFour(4321);

      when(paymentGatewayService.getPaymentById(payment.getId())).thenReturn(payment);

      mvc.perform(MockMvcRequestBuilders.get("/payment/" + payment.getId()))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.status").value(payment.getStatus().getName()))
          .andExpect(jsonPath("$.cardNumberLastFour").value(payment.getCardNumberLastFour()))
          .andExpect(jsonPath("$.expiryMonth").value(payment.getExpiryMonth()))
          .andExpect(jsonPath("$.expiryYear").value(payment.getExpiryYear()))
          .andExpect(jsonPath("$.currency").value(payment.getCurrency()))
          .andExpect(jsonPath("$.amount").value(payment.getAmount()));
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
