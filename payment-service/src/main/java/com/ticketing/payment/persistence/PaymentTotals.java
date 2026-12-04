package com.ticketing.payment.persistence;

import com.ticketing.payment.domain.PaymentStatus;

import java.math.BigDecimal;

/**
 * Read-only projection: how many payments have one status and how much money they hold.
 */
public record PaymentTotals(PaymentStatus status, String currency, long count, BigDecimal totalAmount) {
}
