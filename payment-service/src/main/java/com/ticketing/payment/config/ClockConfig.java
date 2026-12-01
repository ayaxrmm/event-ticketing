package com.ticketing.payment.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * One Clock for the whole service. Code asks the clock for "now" instead of calling Instant.now(),
 * so tests can pass a fixed clock and get predictable times.
 */
@Configuration
public class ClockConfig {
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
