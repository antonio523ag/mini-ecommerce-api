package org.elis.ecommerce.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Proprieta' JWT lette da application.yml (prefisso {@code app.jwt}).
 *
 * @param secret       chiave HMAC codificata in Base64 (almeno 256 bit)
 * @param expirationMs durata del token in millisecondi
 */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank String secret,
        @Positive long expirationMs
) {
}
