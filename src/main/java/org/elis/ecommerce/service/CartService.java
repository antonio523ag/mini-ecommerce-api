package org.elis.ecommerce.service;

import lombok.RequiredArgsConstructor;
import org.elis.ecommerce.entity.Cart;
import org.elis.ecommerce.entity.CartItem;
import org.elis.ecommerce.entity.Coupon;
import org.elis.ecommerce.entity.Product;
import org.elis.ecommerce.exception.OutOfStockException;
import org.elis.ecommerce.exception.ResourceNotFoundException;
import org.elis.ecommerce.repository.CartRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Gestione del carrello dell'utente autenticato.
 * Regola chiave: la quantita' totale di un prodotto nel carrello non puo' superare stockQuantity.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CartService {

    private final CartRepository cartRepository;
    private final ProductService productService;
    private final CouponService couponService;
    private final PricingService pricingService;

    @Transactional(readOnly = true)
    public Cart getCartForUser(String username) {
        return cartRepository.findByUserUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Carrello non trovato per l'utente " + username));
    }

    /** Aggiunge un prodotto; se gia' presente somma la quantita'. */
    public Cart addItem(String username, Long productId, int quantity) {
        requirePositive(quantity);
        Cart cart = getCartForUser(username);
        Product product = productService.findActiveById(productId);

        int alreadyInCart = cart.findItemByProductId(productId).map(CartItem::getQuantity).orElse(0);
        int requested = alreadyInCart + quantity;
        checkStock(product, requested);

        cart.findItemByProductId(productId).ifPresentOrElse(
                item -> item.setQuantity(requested),
                () -> cart.addItem(CartItem.builder().product(product).quantity(quantity).build()));

        return cartRepository.save(cart);
    }

    /** Imposta la quantita' esatta di un prodotto gia' presente nel carrello. */
    public Cart updateItemQuantity(String username, Long productId, int quantity) {
        requirePositive(quantity);
        Cart cart = getCartForUser(username);
        CartItem item = cart.findItemByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Prodotto " + productId + " non presente nel carrello"));
        checkStock(item.getProduct(), quantity);
        item.setQuantity(quantity);
        return cartRepository.save(cart);
    }

    public Cart removeItem(String username, Long productId) {
        Cart cart = getCartForUser(username);
        CartItem item = cart.findItemByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Prodotto " + productId + " non presente nel carrello"));
        cart.removeItem(item);
        return cartRepository.save(cart);
    }

    /** Valida il coupon sul subtotale corrente e lo associa al carrello. */
    public Cart applyCoupon(String username, String couponCode) {
        Cart cart = getCartForUser(username);
        BigDecimal subtotal = pricingService.calculateSubtotal(cart.getItems());
        Coupon coupon = couponService.validateCoupon(couponCode, subtotal);
        cart.setAppliedCoupon(coupon);
        return cartRepository.save(cart);
    }

    public Cart removeCoupon(String username) {
        Cart cart = getCartForUser(username);
        cart.setAppliedCoupon(null);
        return cartRepository.save(cart);
    }

    public Cart clearCart(String username) {
        return clearCart(getCartForUser(username));
    }

    /** Svuota righe e coupon (usato anche dal checkout). */
    public Cart clearCart(Cart cart) {
        cart.clear();
        return cartRepository.save(cart);
    }

    /** Riepilogo prezzi del carrello alla data odierna. */
    @Transactional(readOnly = true)
    public PriceBreakdown calculatePricing(Cart cart) {
        return pricingService.calculate(cart.getItems(), cart.getAppliedCoupon());
    }

    private void checkStock(Product product, int requestedQuantity) {
        if (requestedQuantity > product.getStockQuantity()) {
            throw new OutOfStockException(product.getId(), product.getName(),
                    requestedQuantity, product.getStockQuantity());
        }
    }

    private void requirePositive(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("La quantita' deve essere almeno 1");
        }
    }
}
