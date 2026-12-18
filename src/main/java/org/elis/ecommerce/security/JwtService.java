package org.elis.ecommerce.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.elis.ecommerce.config.JwtProperties;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.List;

/**
 * Generazione e validazione dei JWT firmati HMAC-SHA.
 *
 * <p>I metodi di parsing lanciano {@link JwtException} (es. {@code ExpiredJwtException},
 * {@code SignatureException}, {@code MalformedJwtException}) quando il token non e' valido.</p>
 */
@Service
public class JwtService {

    public static final String ROLES_CLAIM = "roles";

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(JwtProperties properties) {
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.secret()));
        this.expirationMs = properties.expirationMs();
    }

    public String generateToken(UserDetails userDetails) {
        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        Date now = new Date();
        return Jwts.builder()
                .subject(userDetails.getUsername())
                .claim(ROLES_CLAIM, roles)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMs))
                .signWith(signingKey)
                .compact();
    }

    /** @throws JwtException se il token e' scaduto, malformato o firmato con un'altra chiave */
    public String extractUsername(String token) {
        return parseClaims(token).getSubject();
    }

    /** @throws JwtException se il token e' scaduto, malformato o firmato con un'altra chiave */
    public Date extractExpiration(String token) {
        return parseClaims(token).getExpiration();
    }

    /**
     * True se il token e' firmato correttamente, non scaduto e appartiene all'utente indicato.
     * Non lancia eccezioni: ogni problema di parsing restituisce false.
     */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        try {
            Claims claims = parseClaims(token);
            return userDetails.getUsername().equals(claims.getSubject())
                    && claims.getExpiration().after(new Date());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public long getExpirationMs() {
        return expirationMs;
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
