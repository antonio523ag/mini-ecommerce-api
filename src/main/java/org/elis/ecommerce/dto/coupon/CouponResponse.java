package org.elis.ecommerce.dto.coupon;

import org.elis.ecommerce.entity.DiscountType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CouponResponse(
        Long id,
        String code,
        DiscountType discountType,
        BigDecimal discountValue,
        BigDecimal minOrderAmount,
        LocalDate expirationDate,
        Boolean active
) {
}
