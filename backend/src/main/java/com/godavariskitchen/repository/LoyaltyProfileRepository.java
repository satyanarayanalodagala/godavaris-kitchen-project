package com.godavariskitchen.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.LoyaltyProfile;
import com.godavariskitchen.entity.User;

public interface LoyaltyProfileRepository
        extends JpaRepository<LoyaltyProfile, Long> {

    Optional<LoyaltyProfile> findByUser(User user);

    Optional<LoyaltyProfile> findByUserId(Long userId);

    boolean existsByUser(User user);

    boolean existsByUserId(Long userId);
}