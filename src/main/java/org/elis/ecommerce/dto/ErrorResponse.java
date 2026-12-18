package org.elis.ecommerce.dto;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Formato unico degli errori restituiti dall'API.
 *
 * @param fieldErrors solo per errori di validazione (campo -> messaggio), altrimenti mappa vuota
 */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
    public static ErrorResponse of(int status, String error, String message, String path) {
        return new ErrorResponse(LocalDateTime.now(), status, error, message, path, Map.of());
    }
}
