package org.elis.ecommerce.facade;

import lombok.RequiredArgsConstructor;
import org.elis.ecommerce.dto.cart.CartResponse;
import org.elis.ecommerce.entity.Cart;
import org.elis.ecommerce.mapper.CartMapper;
import org.elis.ecommerce.service.CartService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orchestrazione carrello: ogni operazione restituisce il carrello aggiornato
 * con il riepilogo prezzi ricalcolato (subtotale, sconto, spedizione, totale).
 */
@Component
@RequiredArgsConstructor
@Transactional
public class CartFacade {

    private final CartService cartService;
    private final CartMapper cartMapper;

    @Transactional(readOnly = true)
    public CartResponse getCart(String username) {
        return toResponse(cartService.getCartForUser(username));
    }

    public CartResponse addItem(String username, Long productId, int quantity) {
        return toResponse(cartService.addItem(username, productId, quantity));
    }

    public CartResponse updateItem(String username, Long productId, int quantity) {
        return toResponse(cartService.updateItemQuantity(username, productId, quantity));
    }

    public CartResponse removeItem(String username, Long productId) {
        return toResponse(cartService.removeItem(username, productId));
    }

    public CartResponse applyCoupon(String username, String couponCode) {
        return toResponse(cartService.applyCoupon(username, couponCode));
    }

    public CartResponse removeCoupon(String username) {
        return toResponse(cartService.removeCoupon(username));
    }

    public CartResponse clear(String username) {
        return toResponse(cartService.clearCart(username));
    }

    private CartResponse toResponse(Cart cart) {
        return cartMapper.toResponse(cart, cartService.calculatePricing(cart));
    }
}
