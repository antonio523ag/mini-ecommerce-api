package org.elis.ecommerce.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.elis.ecommerce.dto.cart.AddCartItemRequest;
import org.elis.ecommerce.dto.cart.ApplyCouponRequest;
import org.elis.ecommerce.dto.cart.CartResponse;
import org.elis.ecommerce.dto.cart.UpdateCartItemRequest;
import org.elis.ecommerce.facade.CartFacade;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Solo ROLE_CUSTOMER. Lo username viene SEMPRE preso dal token (Authentication),
 * mai dalla richiesta: un utente puo' agire solo sul proprio carrello.
 */
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartFacade cartFacade;

    @GetMapping
    public CartResponse getCart(Authentication authentication) {
        return cartFacade.getCart(authentication.getName());
    }

    @PostMapping("/items")
    public CartResponse addItem(Authentication authentication, @Valid @RequestBody AddCartItemRequest request) {
        return cartFacade.addItem(authentication.getName(), request.productId(), request.quantity());
    }

    @PutMapping("/items/{productId}")
    public CartResponse updateItem(Authentication authentication,
                                   @PathVariable Long productId,
                                   @Valid @RequestBody UpdateCartItemRequest request) {
        return cartFacade.updateItem(authentication.getName(), productId, request.quantity());
    }

    @DeleteMapping("/items/{productId}")
    public CartResponse removeItem(Authentication authentication, @PathVariable Long productId) {
        return cartFacade.removeItem(authentication.getName(), productId);
    }

    @PostMapping("/coupon")
    public CartResponse applyCoupon(Authentication authentication, @Valid @RequestBody ApplyCouponRequest request) {
        return cartFacade.applyCoupon(authentication.getName(), request.code());
    }

    @DeleteMapping("/coupon")
    public CartResponse removeCoupon(Authentication authentication) {
        return cartFacade.removeCoupon(authentication.getName());
    }

    @DeleteMapping
    public CartResponse clear(Authentication authentication) {
        return cartFacade.clear(authentication.getName());
    }
}
