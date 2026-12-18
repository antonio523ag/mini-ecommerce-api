package org.elis.ecommerce.mapper;

import org.elis.ecommerce.dto.cart.CartItemResponse;
import org.elis.ecommerce.dto.cart.CartResponse;
import org.elis.ecommerce.entity.Cart;
import org.elis.ecommerce.entity.CartItem;
import org.elis.ecommerce.service.PriceBreakdown;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface CartMapper {

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "sku", source = "product.sku")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "unitPrice", source = "product.price")
    @Mapping(target = "lineTotal", expression = "java(lineTotal(item))")
    CartItemResponse toItemResponse(CartItem item);

    List<CartItemResponse> toItemResponseList(List<CartItem> items);

    /** Combina il carrello con il riepilogo prezzi gia' calcolato da PricingService. */
    default CartResponse toResponse(Cart cart, PriceBreakdown pricing) {
        if (cart == null) {
            return null;
        }
        List<CartItemResponse> items = toItemResponseList(cart.getItems());
        int totalItems = cart.getItems().stream().mapToInt(CartItem::getQuantity).sum();
        String couponCode = cart.getAppliedCoupon() != null ? cart.getAppliedCoupon().getCode() : null;
        return new CartResponse(
                cart.getId(),
                cart.getUser() != null ? cart.getUser().getUsername() : null,
                items,
                totalItems,
                couponCode,
                pricing.couponApplied(),
                pricing.subtotal(),
                pricing.discount(),
                pricing.discountedSubtotal(),
                pricing.shippingCost(),
                pricing.total());
    }

    default BigDecimal lineTotal(CartItem item) {
        return item.getProduct().getPrice()
                .multiply(BigDecimal.valueOf(item.getQuantity()))
                .setScale(2, RoundingMode.HALF_UP);
    }
}
