package org.elis.ecommerce.exception;

import lombok.Getter;

/** Quantita' richiesta superiore alla giacenza disponibile. Mappata su HTTP 409. */
@Getter
public class OutOfStockException extends RuntimeException {

    private final Long productId;
    private final int requested;
    private final int available;

    public OutOfStockException(Long productId, String productName, int requested, int available) {
        super("Giacenza insufficiente per '" + productName + "': richiesti " + requested
                + ", disponibili " + available);
        this.productId = productId;
        this.requested = requested;
        this.available = available;
    }
}
