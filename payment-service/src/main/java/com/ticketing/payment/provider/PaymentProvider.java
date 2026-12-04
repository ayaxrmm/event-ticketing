package com.ticketing.payment.provider;

import com.ticketing.payment.domain.CardNumber;
import com.ticketing.payment.domain.Money;

/**
 * Port to the outside payment system (a bank or a gateway such as Stripe).
 * The application depends only on this interface; which implementation is used
 * is decided by the property app.payment.provider (see the two @ConditionalOnProperty beans).
 */
public interface PaymentProvider {

    String name();

    ProviderResponse charge(CardNumber card, Money amount);
}
