package org.elis.ecommerce.repository;

import org.elis.ecommerce.entity.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

    Optional<Coupon> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    /** Coupon attivi e non scaduti alla data indicata (scadenza inclusa). */
    @Query("select c from Coupon c where c.active = true and c.expirationDate >= :today order by c.code asc")
    List<Coupon> findValidCoupons(@Param("today") LocalDate today);
}
