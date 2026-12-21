package com.godavariskitchen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.CustomerDeliveryAddress;

@Repository
public interface CustomerDeliveryAddressRepository extends JpaRepository<CustomerDeliveryAddress, Long> {

    List<CustomerDeliveryAddress> findByCustomerIdAndActiveTrueOrderByDefaultAddressDescUpdatedAtDesc(Long customerId);

    Optional<CustomerDeliveryAddress> findByIdAndActiveTrue(Long id);

    Optional<CustomerDeliveryAddress> findFirstByCustomerIdAndDefaultAddressTrueAndActiveTrue(Long customerId);
}