package com.godavariskitchen.repository;

import com.godavariskitchen.entity.CustomerAddress;
import com.godavariskitchen.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerAddressRepository
        extends JpaRepository<CustomerAddress, Long> {

    // Get all active addresses belonging to a customer
    List<CustomerAddress> findByUserAndActiveTrue(User user);

    // Get one active address belonging to a customer
    Optional<CustomerAddress> findByIdAndUserAndActiveTrue(
            Long id,
            User user
    );

    // Check whether the customer already has a default address
    boolean existsByUserAndDefaultAddressTrueAndActiveTrue(
            User user
    );

    // Find the customer's current default address
    Optional<CustomerAddress>
    findByUserAndDefaultAddressTrueAndActiveTrue(
            User user
    );
}