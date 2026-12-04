package com.ticketing.payment.provider;

/**
 * Answer of the payment provider to one charge.
 */
public record ProviderResponse(boolean approved, String message) {

    public static ProviderResponse approve() {
        return new ProviderResponse(true, "Approved");
    }

    public static ProviderResponse decline(String reason) {
        return new ProviderResponse(false, reason);
    }
}
