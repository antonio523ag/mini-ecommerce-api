package org.elis.ecommerce.service;

import lombok.RequiredArgsConstructor;
import org.elis.ecommerce.entity.Coupon;
import org.elis.ecommerce.entity.DiscountType;
import org.elis.ecommerce.exception.DuplicateResourceException;
import org.elis.ecommerce.exception.InvalidCouponException;
import org.elis.ecommerce.exception.ResourceNotFoundException;
import org.elis.ecommerce.repository.CouponRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CouponService {

    private static final BigDecimal MAX_PERCENTAGE = new BigDecimal("100");

    private final CouponRepository couponRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<Coupon> findAll() {
        return couponRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Coupon> findValid() {
        return couponRepository.findValidCoupons(LocalDate.now(clock));
    }

    @Transactional(readOnly = true)
    public Coupon findByCode(String code) {
        return couponRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon " + code + " non trovato"));
    }

    /**
     * Verifica che il coupon possa essere applicato a un carrello con il subtotale indicato.
     * Ogni motivo di rifiuto produce un messaggio specifico.
     *
     * @return il coupon valido
     * @throws InvalidCouponException se inesistente, disattivo, scaduto o sotto la spesa minima
     */
    @Transactional(readOnly = true)
    public Coupon validateCoupon(String code, BigDecimal subtotal) {
        if (code == null || code.isBlank()) {
            throw new InvalidCouponException("Codice coupon mancante");
        }
        Coupon coupon = couponRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new InvalidCouponException("Coupon " + code + " inesistente"));

        if (!Boolean.TRUE.equals(coupon.getActive())) {
            throw new InvalidCouponException("Il coupon " + coupon.getCode() + " non e' attivo");
        }
        if (coupon.getExpirationDate().isBefore(LocalDate.now(clock))) {
            throw new InvalidCouponException("Il coupon " + coupon.getCode() + " e' scaduto il "
                    + coupon.getExpirationDate());
        }
        if (subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new InvalidCouponException("Il coupon " + coupon.getCode()
                    + " richiede una spesa minima di " + coupon.getMinOrderAmount() + " EUR");
        }
        return coupon;
    }

    public Coupon create(Coupon coupon) {
        String code = coupon.getCode().trim().toUpperCase();
        if (couponRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Esiste gia' un coupon con codice " + code);
        }
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE
                && coupon.getDiscountValue().compareTo(MAX_PERCENTAGE) > 0) {
            throw new InvalidCouponException("Uno sconto percentuale non puo' superare il 100%");
        }
        coupon.setId(null);
        coupon.setCode(code);
        return couponRepository.save(coupon);
    }

    public Coupon deactivate(Long id) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", id));
        coupon.setActive(false);
        return couponRepository.save(coupon);
    }
}
