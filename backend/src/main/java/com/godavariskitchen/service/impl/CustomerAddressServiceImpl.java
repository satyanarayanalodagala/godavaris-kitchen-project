package com.godavariskitchen.service.impl;

import com.godavariskitchen.dto.request.CustomerAddressRequest;
import com.godavariskitchen.dto.request.UpdateAddressRequest;
import com.godavariskitchen.dto.response.CustomerAddressResponse;
import com.godavariskitchen.entity.CustomerAddress;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.repository.CustomerAddressRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.CustomerAddressService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CustomerAddressServiceImpl
        implements CustomerAddressService {

    private final CustomerAddressRepository addressRepository;
    private final UserRepository userRepository;

    // ==========================================
    // ADD ADDRESS
    // ==========================================

    @Override
    public CustomerAddressResponse addAddress(
            String email,
            CustomerAddressRequest request) {

        User user = findUser(email);

        boolean makeDefault =
                Boolean.TRUE.equals(request.getDefaultAddress());

        /*
         * If this is the customer's first address,
         * automatically make it the default address.
         */
        boolean hasExistingAddress =
                addressRepository
                        .existsByUserAndDefaultAddressTrueAndActiveTrue(user);

        if (!hasExistingAddress) {
            makeDefault = true;
        }

        /*
         * Only one active address can be the default.
         */
        if (makeDefault) {
            clearDefaultAddress(user);
        }

        CustomerAddress address = CustomerAddress.builder()
                .user(user)
                .addressLine1(request.getAddressLine1().trim())
                .addressLine2(
                        request.getAddressLine2() == null
                                ? null
                                : request.getAddressLine2().trim()
                )
                .city(request.getCity().trim())
                .state(request.getState().trim())
                .pincode(request.getPincode().trim())
                .country(
                        request.getCountry() == null
                                || request.getCountry().isBlank()
                                ? "India"
                                : request.getCountry().trim()
                )
                .addressType(
                        request.getAddressType() == null
                                ? null
                                : request.getAddressType().trim()
                )
                .defaultAddress(makeDefault)
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        CustomerAddress saved =
                addressRepository.save(address);

        return CustomerAddressResponse.fromEntity(saved);
    }

    // ==========================================
    // GET ALL ADDRESSES
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<CustomerAddressResponse> getAddresses(
            String email) {

        User user = findUser(email);

        return addressRepository
                .findByUserAndActiveTrue(user)
                .stream()
                .map(CustomerAddressResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // GET ADDRESS BY ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public CustomerAddressResponse getAddress(
            String email,
            Long addressId) {

        User user = findUser(email);

        CustomerAddress address =
                addressRepository
                        .findByIdAndUserAndActiveTrue(
                                addressId,
                                user
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Address not found"
                                )
                        );

        return CustomerAddressResponse.fromEntity(address);
    }

    // ==========================================
    // UPDATE ADDRESS
    // ==========================================

    @Override
    public CustomerAddressResponse updateAddress(
            String email,
            Long addressId,
            UpdateAddressRequest request) {

        User user = findUser(email);

        CustomerAddress address =
                addressRepository
                        .findByIdAndUserAndActiveTrue(
                                addressId,
                                user
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Address not found"
                                )
                        );

        /*
         * If the customer wants this address to become
         * the default address, remove default status
         * from the existing default address first.
         */
        boolean makeDefault =
                Boolean.TRUE.equals(
                        request.getDefaultAddress()
                );

        if (makeDefault) {
            clearDefaultAddress(user);
        }

        // ==========================================
        // UPDATE ADDRESS LINE 1
        // ==========================================

        address.setAddressLine1(
                request.getAddressLine1().trim()
        );

        // ==========================================
        // UPDATE ADDRESS LINE 2
        // ==========================================

        address.setAddressLine2(
                request.getAddressLine2() == null
                        ? null
                        : request.getAddressLine2().trim()
        );

        // ==========================================
        // UPDATE CITY
        // ==========================================

        address.setCity(
                request.getCity().trim()
        );

        // ==========================================
        // UPDATE STATE
        // ==========================================

        address.setState(
                request.getState().trim()
        );

        // ==========================================
        // UPDATE PINCODE
        // ==========================================

        address.setPincode(
                request.getPincode().trim()
        );

        // ==========================================
        // UPDATE COUNTRY
        // ==========================================

        address.setCountry(
                request.getCountry() == null
                        || request.getCountry().isBlank()
                        ? "India"
                        : request.getCountry().trim()
        );

        // ==========================================
        // UPDATE ADDRESS TYPE
        // ==========================================

        address.setAddressType(
                request.getAddressType()
        );

        // ==========================================
        // UPDATE DEFAULT STATUS
        // ==========================================

        address.setDefaultAddress(makeDefault);

        // ==========================================
        // UPDATE TIMESTAMP
        // ==========================================

        address.setUpdatedAt(
                LocalDateTime.now()
        );

        CustomerAddress updated =
                addressRepository.save(address);

        return CustomerAddressResponse.fromEntity(updated);
    }

    // ==========================================
    // DELETE ADDRESS
    // ==========================================

    @Override
    public void deleteAddress(
            String email,
            Long addressId) {

        User user = findUser(email);

        CustomerAddress address =
                addressRepository
                        .findByIdAndUserAndActiveTrue(
                                addressId,
                                user
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Address not found"
                                )
                        );

        boolean wasDefault =
                Boolean.TRUE.equals(
                        address.getDefaultAddress()
                );

        /*
         * Soft delete.
         */
        address.setActive(false);
        address.setDefaultAddress(false);
        address.setUpdatedAt(
                LocalDateTime.now()
        );

        addressRepository.save(address);

        /*
         * If the deleted address was the default,
         * automatically promote another active address.
         */
        if (wasDefault) {

            List<CustomerAddress> remaining =
                    addressRepository
                            .findByUserAndActiveTrue(user);

            if (!remaining.isEmpty()) {

                CustomerAddress newDefault =
                        remaining.get(0);

                newDefault.setDefaultAddress(true);

                newDefault.setUpdatedAt(
                        LocalDateTime.now()
                );

                addressRepository.save(newDefault);
            }
        }
    }

    // ==========================================
    // SET DEFAULT ADDRESS
    // ==========================================

    @Override
    public CustomerAddressResponse setDefaultAddress(
            String email,
            Long addressId) {

        User user = findUser(email);

        CustomerAddress address =
                addressRepository
                        .findByIdAndUserAndActiveTrue(
                                addressId,
                                user
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Address not found"
                                )
                        );

        /*
         * Remove default status from the current
         * default address.
         */
        clearDefaultAddress(user);

        /*
         * Make the requested address default.
         */
        address.setDefaultAddress(true);

        address.setUpdatedAt(
                LocalDateTime.now()
        );

        CustomerAddress updated =
                addressRepository.save(address);

        return CustomerAddressResponse.fromEntity(updated);
    }

    // ==========================================
    // FIND USER
    // ==========================================

    private User findUser(String email) {

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Customer not found"
                        )
                );
    }

    // ==========================================
    // CLEAR DEFAULT ADDRESS
    // ==========================================

    private void clearDefaultAddress(User user) {

        addressRepository
                .findByUserAndDefaultAddressTrueAndActiveTrue(user)
                .ifPresent(existingDefault -> {

                    existingDefault.setDefaultAddress(false);

                    existingDefault.setUpdatedAt(
                            LocalDateTime.now()
                    );

                    addressRepository.save(
                            existingDefault
                    );
                });
    }
}