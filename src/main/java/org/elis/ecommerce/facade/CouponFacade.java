package org.elis.ecommerce.facade;

import lombok.RequiredArgsConstructor;
import org.elis.ecommerce.dto.coupon.CouponRequest;
import org.elis.ecommerce.dto.coupon.CouponResponse;
import org.elis.ecommerce.mapper.CouponMapper;
import org.elis.ecommerce.service.CouponService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Transactional
public class CouponFacade {

    private final CouponService couponService;
    private final CouponMapper couponMapper;

    @Transactional(readOnly = true)
    public List<CouponResponse> getAll() {
        return couponMapper.toResponseList(couponService.findAll());
    }

    @Transactional(readOnly = true)
    public List<CouponResponse> getValid() {
        return couponMapper.toResponseList(couponService.findValid());
    }

    @Transactional(readOnly = true)
    public CouponResponse getByCode(String code) {
        return couponMapper.toResponse(couponService.findByCode(code));
    }

    public CouponResponse create(CouponRequest request) {
        return couponMapper.toResponse(couponService.create(couponMapper.toEntity(request)));
    }

    public CouponResponse deactivate(Long id) {
        return couponMapper.toResponse(couponService.deactivate(id));
    }
}
