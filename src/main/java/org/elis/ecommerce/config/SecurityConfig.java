package org.elis.ecommerce.config;

import org.elis.ecommerce.security.JsonSecurityErrorHandler;
import org.elis.ecommerce.security.JwtAuthenticationFilter;
import org.elis.ecommerce.security.JwtService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configurazione stateless con JWT.
 *
 * <p>Il filtro JWT NON e' un @Component: viene creato qui, cosi' non viene registrato due volte
 * (una dal container servlet, una dalla security chain) e nei test {@code @WebMvcTest}
 * basta {@code @Import(SecurityConfig.class)} + {@code @MockitoBean} di JwtService e UserDetailsService.</p>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String ADMIN = "ADMIN";
    private static final String CUSTOMER = "CUSTOMER";

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    public SecurityConfig(JwtService jwtService, UserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        JsonSecurityErrorHandler errorHandler = new JsonSecurityErrorHandler();

        http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // necessario per visualizzare la H2 console (usa i frame)
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .authorizeHttpRequests(auth -> auth
                        // ---- pubblici ----
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/products", "/api/products/**").permitAll()
                        .requestMatchers("/h2-console", "/h2-console/**").permitAll()
                        .requestMatchers("/error").permitAll()

                        // ---- prodotti: scrittura solo ADMIN ----
                        .requestMatchers("/api/products", "/api/products/**").hasRole(ADMIN)

                        // ---- carrello: solo CUSTOMER (il proprio) ----
                        .requestMatchers("/api/cart", "/api/cart/**").hasRole(CUSTOMER)

                        // ---- ordini ----
                        .requestMatchers(HttpMethod.POST, "/api/orders/checkout").hasRole(CUSTOMER)
                        .requestMatchers("/api/orders/my", "/api/orders/my/**").hasRole(CUSTOMER)
                        .requestMatchers("/api/orders", "/api/orders/**").hasRole(ADMIN)

                        // ---- coupon ----
                        .requestMatchers(HttpMethod.GET, "/api/coupons/valid").authenticated()
                        .requestMatchers("/api/coupons", "/api/coupons/**").hasRole(ADMIN)

                        .anyRequest().authenticated()
                )
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(errorHandler)   // 401
                        .accessDeniedHandler(errorHandler))       // 403
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, userDetailsService),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
