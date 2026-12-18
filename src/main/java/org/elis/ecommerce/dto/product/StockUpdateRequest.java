package org.elis.ecommerce.dto.product;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record StockUpdateRequest(
        @NotNull(message = "La giacenza e' obbligatoria")
        @Min(value = 0, message = "La giacenza non puo' essere negativa")
        Integer stockQuantity
) {
}
