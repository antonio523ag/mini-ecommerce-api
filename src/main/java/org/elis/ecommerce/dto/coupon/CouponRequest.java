package org.elis.ecommerce.dto.coupon;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.elis.ecommerce.entity.DiscountType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CouponRequest(
        @NotBlank(message = "Il codice e' obbligatorio")
        @Pattern(regexp = "^[A-Za-z0-9_-]{3,30}$", message = "Il codice deve avere 3-30 caratteri alfanumerici")
        String code,

        @NotNull(message = "Il tipo di sconto e' obbligatorio")
        DiscountType discountType,

        @NotNull(message = "Il valore dello sconto e' obbligatorio")
        @Positive(message = "Il valore dello sconto deve essere positivo")
        BigDecimal discountValue,

        @NotNull(message = "La spesa minima e' obbligatoria")
        @DecimalMin(value = "0.00", message = "La spesa minima non puo' essere negativa")
        BigDecimal minOrderAmount,

        @NotNull(message = "La data di scadenza e' obbligatoria")
        @FutureOrPresent(message = "La data di scadenza non puo' essere nel passato")
        LocalDate expirationDate,

        /* Se null il coupon viene creato attivo. */
        Boolean active
) {
}
