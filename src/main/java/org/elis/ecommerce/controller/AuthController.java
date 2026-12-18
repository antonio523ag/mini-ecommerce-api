package org.elis.ecommerce.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.elis.ecommerce.dto.auth.AuthResponse;
import org.elis.ecommerce.dto.auth.LoginRequest;
import org.elis.ecommerce.dto.auth.RegisterRequest;
import org.elis.ecommerce.facade.AuthFacade;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthFacade authFacade;

    /** Pubblico. Crea un utente ROLE_CUSTOMER con carrello vuoto. 201 + token. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authFacade.register(request);
    }

    /** Pubblico. 200 + token, 401 se credenziali errate. */
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authFacade.login(request);
    }
}
