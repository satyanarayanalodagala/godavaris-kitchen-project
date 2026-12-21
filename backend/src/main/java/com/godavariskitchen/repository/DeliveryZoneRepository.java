package com.godavariskitchen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.DeliveryZone;

@Repository
public interface DeliveryZoneRepository extends JpaRepository<DeliveryZone, Long> {

    List<DeliveryZone> findByActiveTrueOrderByMinDistanceKmAsc();

    Optional<DeliveryZone> findByZoneCodeIgnoreCase(String zoneCode);

    boolean existsByZoneCodeIgnoreCase(String zoneCode);
}