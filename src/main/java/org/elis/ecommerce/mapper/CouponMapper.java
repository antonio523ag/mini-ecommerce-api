package org.elis.ecommerce.mapper;

import org.elis.ecommerce.dto.coupon.CouponRequest;
import org.elis.ecommerce.dto.coupon.CouponResponse;
import org.elis.ecommerce.entity.Coupon;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface CouponMapper {

    CouponResponse toResponse(Coupon coupon);

    List<CouponResponse> toResponseList(List<Coupon> coupons);

    /** Il codice viene normalizzato in maiuscolo. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "code", expression = "java(request.code() == null ? null : request.code().trim().toUpperCase())")
    @Mapping(target = "active", source = "active", defaultValue = "true")
    Coupon toEntity(CouponRequest request);
}
