package com.checkout.payment.gateway.exception;

import com.checkout.payment.gateway.model.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@ControllerAdvice
public class CommonExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(CommonExceptionHandler.class);

  @ExceptionHandler(PaymentNotFoundException.class)
  public ResponseEntity<ErrorResponse> handlePaymentNotFoundException(PaymentNotFoundException ex,
      HttpServletRequest request) {
    LOG.warn("Payment not found method={} path={} status={}", request.getMethod(),
        request.getRequestURI(), HttpStatus.NOT_FOUND.value());
    return new ResponseEntity<>(new ErrorResponse(ex.getMessage()), HttpStatus.NOT_FOUND);
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponse> handleMethodArgumentTypeMismatchException(
      MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
    String paramName = ex.getName();
    String requiredType =
        ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown";
    LOG.warn("Invalid request parameter method={} path={} parameter={} expectedType={} status={}",
        request.getMethod(), request.getRequestURI(), paramName, requiredType,
        HttpStatus.BAD_REQUEST.value());
    String message = String.format("Invalid type for parameter '%s'. Expected type: %s.", paramName,
        requiredType);
    return new ResponseEntity<>(new ErrorResponse(message), HttpStatus.BAD_REQUEST);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleMethodArgumentNotValidException(
      MethodArgumentNotValidException ex, HttpServletRequest request) {
    LOG.warn("Payment request validation failed method={} path={} errorCount={} status={}",
        request.getMethod(), request.getRequestURI(), ex.getBindingResult().getErrorCount(),
        HttpStatus.BAD_REQUEST.value());
    List<String> errors = ex.getBindingResult().getAllErrors().stream()
        .map(ObjectError::getDefaultMessage).filter(Objects::nonNull)
        .toList();
    return new ResponseEntity<>(
        ErrorResponse.rejected(ErrorMessages.INVALID_PAYMENT_REQUEST, errors),
        HttpStatus.BAD_REQUEST);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponse> handleHttpMessageNotReadableException(
      HttpMessageNotReadableException ex, HttpServletRequest request) {
    LOG.warn("Payment request body could not be read method={} path={} status={}",
        request.getMethod(), request.getRequestURI(), HttpStatus.BAD_REQUEST.value());
    return new ResponseEntity<>(ErrorResponse.rejected(ErrorMessages.INVALID_REQUEST_BODY),
        HttpStatus.BAD_REQUEST);
  }

  @ExceptionHandler(BankUnavailableException.class)
  public ResponseEntity<ErrorResponse> handleBankUnavailableException(BankUnavailableException ex,
      HttpServletRequest request) {
    LOG.warn("Bank API unavailable method={} path={} reason={} status={}", request.getMethod(),
        request.getRequestURI(), ex.getMessage(), HttpStatus.SERVICE_UNAVAILABLE.value());
    return new ResponseEntity<>(new ErrorResponse(ex.getMessage()),
        HttpStatus.SERVICE_UNAVAILABLE);
  }

  @ExceptionHandler(InvalidBankRequestException.class)
  public ResponseEntity<ErrorResponse> handleInvalidBankRequestException(
      InvalidBankRequestException ex, HttpServletRequest request) {
    LOG.error("Invalid request sent to bank API method={} path={} reason={} status={}",
        request.getMethod(), request.getRequestURI(), ex.getMessage(),
        HttpStatus.INTERNAL_SERVER_ERROR.value());
    return new ResponseEntity<>(new ErrorResponse(ex.getMessage()),
        HttpStatus.INTERNAL_SERVER_ERROR);
  }
}
