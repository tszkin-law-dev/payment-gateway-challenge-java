package com.checkout.payment.gateway.service;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.checkout.payment.gateway.client.BankClient;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.BankUnavailableException;
import com.checkout.payment.gateway.exception.ErrorMessages;
import com.checkout.payment.gateway.exception.InvalidBankRequestException;
import com.checkout.payment.gateway.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.model.BankResponse;
import com.checkout.payment.gateway.model.PaymentResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import com.checkout.payment.gateway.util.CardDetailsFormatter;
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

  @Mock
  private BankClient bankClient;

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
      assertEquals(ErrorMessages.PAYMENT_NOT_FOUND, exception.getMessage());
      verify(paymentsRepository, times(1)).get(nonExistingId);
    }
  }

  @Nested
  @DisplayName("processPayment")
  class ProcessPayment {

    @Test
    void whenBankReturnsAuthorizedThenPaymentIsProcessedWithAuthorizedStatus() {
      PostPaymentRequest request = TestData.validPostPaymentRequest();
      BankResponse bankResponse = TestData.authorizedBankResponse();

      when(bankClient.processPayment(request)).thenReturn(bankResponse);

      PaymentResponse result = paymentGatewayService.processPayment(request);

      assertThat(result.getId()).isNotNull();
      assertEquals(PaymentStatus.AUTHORIZED, result.getStatus());
      assertEquals(CardDetailsFormatter.getLastFourDigits(request.getCardNumber()),
          result.getCardNumberLastFour());
      assertEquals(request.getExpiryMonth(), result.getExpiryMonth());
      assertEquals(request.getExpiryYear(), result.getExpiryYear());
      assertEquals(request.getCurrency(), result.getCurrency());
      assertEquals(request.getAmount(), result.getAmount());

      verify(bankClient, times(1)).processPayment(request);
      verify(paymentsRepository, times(1)).add(result);
    }

    @Test
    void whenBankReturnsDeclinedThenPaymentIsProcessedWithDeclinedStatus() {
      PostPaymentRequest request = TestData.validPostPaymentRequest();
      BankResponse bankResponse = TestData.declinedBankResponse();

      when(bankClient.processPayment(request)).thenReturn(bankResponse);

      PaymentResponse result = paymentGatewayService.processPayment(request);

      assertThat(result.getId()).isNotNull();
      assertEquals(PaymentStatus.DECLINED, result.getStatus());
      assertEquals(CardDetailsFormatter.getLastFourDigits(request.getCardNumber()),
          result.getCardNumberLastFour());
      assertEquals(request.getExpiryMonth(), result.getExpiryMonth());
      assertEquals(request.getExpiryYear(), result.getExpiryYear());
      assertEquals(request.getCurrency(), result.getCurrency());
      assertEquals(request.getAmount(), result.getAmount());

      verify(bankClient, times(1)).processPayment(request);
      verify(paymentsRepository, times(1)).add(result);
    }

    @Test
    void whenBankClientThrowsInvalidBankRequestExceptionThenExceptionIsPropagated() {
      PostPaymentRequest request = TestData.validPostPaymentRequest();

      when(bankClient.processPayment(request)).thenThrow(
          new InvalidBankRequestException());

      InvalidBankRequestException ex = assertThrows(InvalidBankRequestException.class,
          () -> paymentGatewayService.processPayment(request));
      assertEquals(ErrorMessages.INVALID_BANK_REQUEST, ex.getMessage());

      verify(bankClient, times(1)).processPayment(request);
      verify(paymentsRepository, never()).add(any());
    }

    @Test
    void whenBankClientThrowsBankUnavailableExceptionFromServiceUnavailableThenExceptionIsPropagated() {
      PostPaymentRequest request = TestData.validPostPaymentRequest();

      when(bankClient.processPayment(request)).thenThrow(
          BankUnavailableException.serviceUnavailable());

      BankUnavailableException ex = assertThrows(BankUnavailableException.class,
          () -> paymentGatewayService.processPayment(request));
      assertEquals(ErrorMessages.BANK_API_UNAVAILABLE, ex.getMessage());

      verify(bankClient, times(1)).processPayment(request);
      verify(paymentsRepository, never()).add(any());
    }

    @Test
    void whenBankClientThrowsBankUnavailableExceptionFromFailedResourceAccessThenExceptionIsPropagated() {
      PostPaymentRequest request = TestData.validPostPaymentRequest();

      when(bankClient.processPayment(request)).thenThrow(
          BankUnavailableException.unreachable());

      BankUnavailableException ex = assertThrows(BankUnavailableException.class,
          () -> paymentGatewayService.processPayment(request));
      assertEquals(ErrorMessages.BANK_API_UNREACHABLE, ex.getMessage());

      verify(bankClient, times(1)).processPayment(request);
      verify(paymentsRepository, never()).add(any());
    }
  }
}
