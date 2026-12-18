package org.elis.ecommerce.facade;

import lombok.RequiredArgsConstructor;
import org.elis.ecommerce.dto.auth.AuthResponse;
import org.elis.ecommerce.dto.auth.LoginRequest;
import org.elis.ecommerce.dto.auth.RegisterRequest;
import org.elis.ecommerce.entity.User;
import org.elis.ecommerce.security.JwtService;
import org.elis.ecommerce.service.UserService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AuthFacade {

    private final UserService userService;
    private final UserDetailsService userDetailsService;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    /** Registra un CUSTOMER (con carrello vuoto) e restituisce subito un token valido. */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        User user = userService.registerCustomer(request.username(), request.email(), request.password());
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getUsername());
        return toAuthResponse(userDetails);
    }

    /** @throws org.springframework.security.authentication.BadCredentialsException se le credenziali sono errate */
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        return toAuthResponse(userDetails);
    }

    private AuthResponse toAuthResponse(UserDetails userDetails) {
        String role = userDetails.getAuthorities().stream()
                .findFirst()
                .map(a -> a.getAuthority())
                .orElse(null);
        return AuthResponse.bearer(jwtService.generateToken(userDetails), jwtService.getExpirationMs(),
                userDetails.getUsername(), role);
    }
}
