
package com.godavariskitchen.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.Coupon;

@Repository
public interface CouponRepository extends JpaRepository<Coupon, Long> {

    // Find coupon using coupon code
    Optional<Coupon> findByCodeIgnoreCase(String code);

    // Check whether coupon code already exists
    boolean existsByCodeIgnoreCase(String code);
}
