package com.ticketing.payment.provider;

import com.ticketing.payment.config.PaymentProperties;
import com.ticketing.payment.domain.CardNumber;
import com.ticketing.payment.domain.Money;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default provider for dev, docker and the demo.
 * Approves every card except the test cards listed in app.payment.declined-cards
 * (4000000000000002), so the failure path of the saga can be shown on demand.
 */
@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "stub", matchIfMissing = true)
public class StubPaymentProvider implements PaymentProvider {
    private final PaymentProperties properties;

    public StubPaymentProvider(PaymentProperties properties) {
        this.properties = properties;
    }

    @Override
    public String name() {
        return "STUB";
    }

    @Override
    public ProviderResponse charge(CardNumber card, Money amount) {
        if (properties.declinedCards().contains(card.value())) {
            return ProviderResponse.decline("Card declined");
        }
        return ProviderResponse.approve();
    }
}
