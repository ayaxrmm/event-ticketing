package com.ticketing.payment.web.dto;

import com.ticketing.payment.domain.PaymentStatus;

import java.math.BigDecimal;

public record PaymentTotalsResponse(PaymentStatus status, String currency, long count, BigDecimal totalAmount) {
}
