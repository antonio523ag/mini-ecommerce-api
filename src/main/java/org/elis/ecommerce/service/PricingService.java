package org.elis.ecommerce.service;

import org.elis.ecommerce.entity.CartItem;
import org.elis.ecommerce.entity.Coupon;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Logica PURA di calcolo prezzi: nessun repository, nessun accesso al DB.
 * Tutti gli importi sono BigDecimal con scala 2 e arrotondamento HALF_UP.
 *
 * <p>Per i test unitari: {@code new PricingService(Clock.fixed(...))} oppure usare
 * direttamente i metodi che ricevono la data di riferimento.</p>
 */
@Service
public class PricingService {

    public static final int SCALE = 2;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    public static final BigDecimal FREE_SHIPPING_THRESHOLD = new BigDecimal("50.00");
    public static final BigDecimal STANDARD_SHIPPING_COST = new BigDecimal("5.99");

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE, ROUNDING);
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private final Clock clock;

    public PricingService(Clock clock) {
        this.clock = clock;
    }

    // ------------------------------------------------------------------
    // Subtotale
    // ------------------------------------------------------------------

    /** prezzo unitario * quantita', scala 2. */
    public BigDecimal calculateLineTotal(BigDecimal unitPrice, int quantity) {
        Objects.requireNonNull(unitPrice, "unitPrice");
        if (quantity < 0) {
            throw new IllegalArgumentException("La quantita' non puo' essere negativa");
        }
        return unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(SCALE, ROUNDING);
    }

    /** Somma di (prezzo * quantita') per tutte le righe del carrello. Lista vuota -> 0.00. */
    public BigDecimal calculateSubtotal(List<CartItem> items) {
        if (items == null || items.isEmpty()) {
            return ZERO;
        }
        return items.stream()
                .map(i -> calculateLineTotal(i.getProduct().getPrice(), i.getQuantity()))
                .reduce(ZERO, BigDecimal::add)
                .setScale(SCALE, ROUNDING);
    }

    // ------------------------------------------------------------------
    // Coupon
    // ------------------------------------------------------------------

    /**
     * Il coupon e' applicabile se: non null, attivo, non scaduto alla data di riferimento
     * (la data di scadenza e' inclusa) e subtotal >= minOrderAmount.
     */
    public boolean isCouponApplicable(Coupon coupon, BigDecimal subtotal, LocalDate referenceDate) {
        if (coupon == null || subtotal == null) {
            return false;
        }
        boolean active = Boolean.TRUE.equals(coupon.getActive());
        boolean notExpired = coupon.getExpirationDate() != null
                && !coupon.getExpirationDate().isBefore(referenceDate);
        boolean minReached = coupon.getMinOrderAmount() == null
                || subtotal.compareTo(coupon.getMinOrderAmount()) >= 0;
        return active && notExpired && minReached;
    }

    /**
     * Sconto da applicare al subtotale. Restituisce 0.00 se il coupon non e' applicabile.
     * Lo sconto non supera mai il subtotale (il totale scontato non puo' essere negativo).
     */
    public BigDecimal calculateDiscount(Coupon coupon, BigDecimal subtotal, LocalDate referenceDate) {
        if (!isCouponApplicable(coupon, subtotal, referenceDate)) {
            return ZERO;
        }
        BigDecimal discount = switch (coupon.getDiscountType()) {
            case PERCENTAGE -> subtotal.multiply(coupon.getDiscountValue())
                    .divide(ONE_HUNDRED, SCALE, ROUNDING);
            case FIXED -> coupon.getDiscountValue().setScale(SCALE, ROUNDING);
        };
        if (discount.signum() < 0) {
            return ZERO;
        }
        return discount.min(subtotal).setScale(SCALE, ROUNDING);
    }

    /** subtotal - discount, con minimo 0.00. */
    public BigDecimal applyDiscount(BigDecimal subtotal, BigDecimal discount) {
        BigDecimal result = subtotal.subtract(discount);
        return result.signum() < 0 ? ZERO : result.setScale(SCALE, ROUNDING);
    }

    // ------------------------------------------------------------------
    // Spedizione
    // ------------------------------------------------------------------

    /** Spedizione gratuita se il subtotale scontato e' >= 50.00, altrimenti 5.99. */
    public BigDecimal calculateShipping(BigDecimal discountedSubtotal) {
        Objects.requireNonNull(discountedSubtotal, "discountedSubtotal");
        return discountedSubtotal.compareTo(FREE_SHIPPING_THRESHOLD) >= 0 ? ZERO : STANDARD_SHIPPING_COST;
    }

    // ------------------------------------------------------------------
    // Calcolo completo
    // ------------------------------------------------------------------

    /** Calcolo completo usando la data odierna (dal Clock iniettato). */
    public PriceBreakdown calculate(List<CartItem> items, Coupon coupon) {
        return calculate(items, coupon, LocalDate.now(clock));
    }

    /** Calcolo completo a una data di riferimento esplicita (comodo nei test). */
    public PriceBreakdown calculate(List<CartItem> items, Coupon coupon, LocalDate referenceDate) {
        BigDecimal subtotal = calculateSubtotal(items);
        return calculateFromSubtotal(subtotal, coupon, referenceDate);
    }

    /** Variante che parte da un subtotale gia' noto: ideale per @CsvSource. */
    public PriceBreakdown calculateFromSubtotal(BigDecimal subtotal, Coupon coupon, LocalDate referenceDate) {
        BigDecimal normalizedSubtotal = subtotal.setScale(SCALE, ROUNDING);
        BigDecimal discount = calculateDiscount(coupon, normalizedSubtotal, referenceDate);
        BigDecimal discounted = applyDiscount(normalizedSubtotal, discount);
        BigDecimal shipping = calculateShipping(discounted);
        BigDecimal total = discounted.add(shipping).setScale(SCALE, ROUNDING);
        return new PriceBreakdown(normalizedSubtotal, discount, discounted, shipping, total,
                discount.signum() > 0);
    }

    /** Data odierna secondo il Clock dell'applicazione. */
    public LocalDate today() {
        return LocalDate.now(clock);
    }
}
