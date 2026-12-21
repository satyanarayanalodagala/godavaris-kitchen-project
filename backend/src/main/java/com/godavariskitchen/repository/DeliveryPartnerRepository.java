package com.godavariskitchen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.DeliveryPartner;
import com.godavariskitchen.enums.DeliveryPartnerDutyStatus;

@Repository
public interface DeliveryPartnerRepository extends JpaRepository<DeliveryPartner, Long> {

    Optional<DeliveryPartner> findByEmailIgnoreCase(String email);

    Optional<DeliveryPartner> findByPhone(String phone);

    Optional<DeliveryPartner> findByPartnerCodeIgnoreCase(String partnerCode);

    Optional<DeliveryPartner> findByUserId(Long userId);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPhone(String phone);

    List<DeliveryPartner> findByActiveTrueAndAvailableForOrdersTrueOrderByAverageRatingDesc();

    List<DeliveryPartner> findByDutyStatus(DeliveryPartnerDutyStatus dutyStatus);
}