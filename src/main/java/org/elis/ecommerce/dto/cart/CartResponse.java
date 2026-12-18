package org.elis.ecommerce.dto.cart;

import java.math.BigDecimal;
import java.util.List;

/**
 * Carrello con il riepilogo prezzi calcolato da PricingService.
 *
 * @param couponCode    codice del coupon associato al carrello (anche se al momento non applicabile)
 * @param couponApplied true se il coupon e' effettivamente applicato al totale corrente
 */
public record CartResponse(
        Long cartId,
        String username,
        List<CartItemResponse> items,
        int totalItems,
        String couponCode,
        boolean couponApplied,
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal discountedSubtotal,
        BigDecimal shippingCost,
        BigDecimal total
) {
}
