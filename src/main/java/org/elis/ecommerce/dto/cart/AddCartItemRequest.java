package org.elis.ecommerce.dto.cart;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AddCartItemRequest(
        @NotNull(message = "L'id prodotto e' obbligatorio")
        @Positive(message = "L'id prodotto deve essere positivo")
        Long productId,

        @NotNull(message = "La quantita' e' obbligatoria")
        @Positive(message = "La quantita' deve essere almeno 1")
        Integer quantity
) {
}
