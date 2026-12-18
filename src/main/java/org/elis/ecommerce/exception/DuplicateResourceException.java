package org.elis.ecommerce.exception;

/** Violazione di un vincolo di unicita' (sku, codice coupon, username, email). Mappata su HTTP 409. */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
