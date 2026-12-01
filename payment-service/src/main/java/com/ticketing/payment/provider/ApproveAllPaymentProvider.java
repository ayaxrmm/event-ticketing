package com.ticketing.payment.provider;

import com.ticketing.payment.domain.CardNumber;
import com.ticketing.payment.domain.Money;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Second provider, switched on with app.payment.provider=approve-all.
 * Approves every card, even the "declined" test card. Useful for load tests,
 * where we want every booking to reach CONFIRMED.
 */
@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "approve-all")
public class ApproveAllPaymentProvider implements PaymentProvider {

    @Override
    public String name() {
        return "APPROVE_ALL";
    }

    @Override
    public ProviderResponse charge(CardNumber card, Money amount) {
        return ProviderResponse.approve();
    }
}
