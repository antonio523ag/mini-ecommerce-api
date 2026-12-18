package org.elis.ecommerce.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Espone un {@link Clock} come bean: i service che dipendono dalla data odierna
 * (scadenza coupon, data ordine) diventano testabili con {@code Clock.fixed(...)}.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
