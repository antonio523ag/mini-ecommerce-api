package org.elis.ecommerce.dto.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Lo username e' obbligatorio") String username,
        @NotBlank(message = "La password e' obbligatoria") String password
) {
}
