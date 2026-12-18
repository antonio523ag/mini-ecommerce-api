package org.elis.ecommerce.dto.cart;

import jakarta.validation.constraints.NotBlank;

public record ApplyCouponRequest(
        @NotBlank(message = "Il codice coupon e' obbligatorio") String code
) {
}
