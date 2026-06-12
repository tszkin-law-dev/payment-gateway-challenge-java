package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.client.BankClient;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.model.BankResponse;
import com.checkout.payment.gateway.model.PaymentResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import com.checkout.payment.gateway.util.CardDetailsFormatter;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PaymentGatewayService {

  private static final Logger LOG = LoggerFactory.getLogger(PaymentGatewayService.class);

  private final PaymentsRepository paymentsRepository;
  private final BankClient bankClient;

  public PaymentGatewayService(PaymentsRepository paymentsRepository, BankClient bankClient) {
    this.paymentsRepository = paymentsRepository;
    this.bankClient = bankClient;
  }

  public PaymentResponse getPaymentById(UUID id) {
    LOG.debug("Retrieving payment id={}", id);
    return paymentsRepository.get(id)
        .orElseThrow(PaymentNotFoundException::new);
  }

  public PaymentResponse processPayment(PostPaymentRequest request) {
    BankResponse bankResponse = bankClient.processPayment(request);

    PaymentStatus status = bankResponse.getAuthorized() ? PaymentStatus.AUTHORIZED
        : PaymentStatus.DECLINED;

    PaymentResponse response = PaymentResponse.builder()
        .id(UUID.randomUUID())
        .status(status)
        .cardNumberLastFour(CardDetailsFormatter.getLastFourDigits(request.getCardNumber()))
        .expiryMonth(request.getExpiryMonth())
        .expiryYear(request.getExpiryYear())
        .currency(request.getCurrency())
        .amount(request.getAmount())
        .build();

    paymentsRepository.add(response);
    LOG.debug("Payment processed id={} status={} amount={} currency={}", response.getId(),
        response.getStatus(), response.getAmount(), response.getCurrency());

    return response;
  }
}
