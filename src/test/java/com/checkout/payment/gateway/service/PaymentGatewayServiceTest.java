package com.checkout.payment.gateway.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.checkout.payment.gateway.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.model.PaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import com.checkout.payment.gateway.util.TestData;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentGatewayServiceTest {

  @Mock
  private PaymentsRepository paymentsRepository;

  @InjectMocks
  private PaymentGatewayService paymentGatewayService;

  @Nested
  @DisplayName("getPaymentById")
  class GetPaymentById {

    @Test
    void whenGetPaymentByIdWithExistingIdThenPaymentIsReturned() {
      PaymentResponse expected = TestData.validPaymentResponse();

      when(paymentsRepository.get(expected.getId())).thenReturn(Optional.of(expected));

      PaymentResponse result = paymentGatewayService.getPaymentById(expected.getId());

      assertEquals(expected, result);
      verify(paymentsRepository, times(1)).get(expected.getId());
    }

    @Test
    void whenGetPaymentByIdWithNonExistingIdThenPaymentNotFoundExceptionIsThrown() {
      UUID nonExistingId = UUID.randomUUID();
      when(paymentsRepository.get(nonExistingId)).thenReturn(Optional.empty());

      PaymentNotFoundException exception = assertThrows(PaymentNotFoundException.class,
          () -> paymentGatewayService.getPaymentById(nonExistingId));
      assertEquals("Payment not found", exception.getMessage());
      verify(paymentsRepository, times(1)).get(nonExistingId);
    }
  }
}
