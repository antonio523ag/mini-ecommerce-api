package org.elis.ecommerce.exception;

/** Checkout richiesto su carrello vuoto. Mappata su HTTP 400. */
public class EmptyCartException extends RuntimeException {

    public EmptyCartException() {
        super("Impossibile completare il checkout: il carrello e' vuoto");
    }
}
