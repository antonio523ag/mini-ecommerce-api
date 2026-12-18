package org.elis.ecommerce.service;

import java.math.BigDecimal;

/**
 * Risultato immutabile del calcolo prezzi.
 *
 * @param subtotal           somma di prezzo * quantita'
 * @param discount           sconto effettivamente applicato (0.00 se coupon assente o non applicabile)
 * @param discountedSubtotal subtotal - discount, mai negativo
 * @param shippingCost       0.00 se discountedSubtotal >= 50.00, altrimenti 5.99
 * @param total              discountedSubtotal + shippingCost
 * @param couponApplied      true se il coupon ha prodotto uno sconto
 */
public record PriceBreakdown(
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal discountedSubtotal,
        BigDecimal shippingCost,
        BigDecimal total,
        boolean couponApplied
) {
}
