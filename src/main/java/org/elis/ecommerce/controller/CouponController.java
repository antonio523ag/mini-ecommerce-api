package org.elis.ecommerce.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.elis.ecommerce.dto.coupon.CouponRequest;
import org.elis.ecommerce.dto.coupon.CouponResponse;
import org.elis.ecommerce.facade.CouponFacade;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GET /valid: qualsiasi utente autenticato. Tutto il resto: solo ROLE_ADMIN.
 */
@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponFacade couponFacade;

    @GetMapping("/valid")
    public List<CouponResponse> getValid() {
        return couponFacade.getValid();
    }

    @GetMapping
    public List<CouponResponse> getAll() {
        return couponFacade.getAll();
    }

    @GetMapping("/{code}")
    public CouponResponse getByCode(@PathVariable String code) {
        return couponFacade.getByCode(code);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CouponResponse create(@Valid @RequestBody CouponRequest request) {
        return couponFacade.create(request);
    }

    @PatchMapping("/{id}/deactivate")
    public CouponResponse deactivate(@PathVariable Long id) {
        return couponFacade.deactivate(id);
    }
}
