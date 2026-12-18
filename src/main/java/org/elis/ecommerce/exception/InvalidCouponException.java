package org.elis.ecommerce.exception;

/** Coupon inesistente, disattivo, scaduto, sotto soglia minima o con dati incoerenti. Mappata su HTTP 400. */
public class InvalidCouponException extends RuntimeException {

    public InvalidCouponException(String message) {
        super(message);
    }
}
