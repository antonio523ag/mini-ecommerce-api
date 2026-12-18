package org.elis.ecommerce.dto.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank(message = "Lo SKU e' obbligatorio")
        @Size(max = 40)
        String sku,

        @NotBlank(message = "Il nome e' obbligatorio")
        @Size(max = 120)
        String name,

        @Size(max = 1000)
        String description,

        @NotNull(message = "Il prezzo e' obbligatorio")
        @DecimalMin(value = "0.01", message = "Il prezzo deve essere maggiore di zero")
        @Digits(integer = 8, fraction = 2, message = "Il prezzo ammette al massimo 2 decimali")
        BigDecimal price,

        @NotNull(message = "La giacenza e' obbligatoria")
        @Min(value = 0, message = "La giacenza non puo' essere negativa")
        Integer stockQuantity,

        /* Se null il prodotto viene creato attivo. */
        Boolean active
) {
}
