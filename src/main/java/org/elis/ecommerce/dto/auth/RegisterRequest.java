package org.elis.ecommerce.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Lo username e' obbligatorio")
        @Size(min = 3, max = 50, message = "Lo username deve avere tra 3 e 50 caratteri")
        String username,

        @NotBlank(message = "L'email e' obbligatoria")
        @Email(message = "Formato email non valido")
        String email,

        @NotBlank(message = "La password e' obbligatoria")
        @Size(min = 6, max = 100, message = "La password deve avere almeno 6 caratteri")
        String password
) {
}
