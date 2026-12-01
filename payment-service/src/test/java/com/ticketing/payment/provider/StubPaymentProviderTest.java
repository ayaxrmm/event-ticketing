package com.ticketing.payment.provider;

import com.ticketing.payment.config.PaymentProperties;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.ticketing.payment.domain.TestPayments.DECLINED_CARD;
import static com.ticketing.payment.domain.TestPayments.GOOD_CARD;
import static com.ticketing.payment.domain.TestPayments.kzt;
import static org.assertj.core.api.Assertions.assertThat;

class StubPaymentProviderTest {
    private final StubPaymentProvider provider =
            new StubPaymentProvider(new PaymentProperties("stub", List.of("4000000000000002")));

    @Test
    void approvesNormalCard() {
        assertThat(provider.charge(GOOD_CARD, kzt("100")).approved()).isTrue();
    }

    @Test
    void declinesTestCardFromProperties() {
        ProviderResponse response = provider.charge(DECLINED_CARD, kzt("100"));

        assertThat(response.approved()).isFalse();
        assertThat(response.message()).isEqualTo("Card declined");
    }
}
