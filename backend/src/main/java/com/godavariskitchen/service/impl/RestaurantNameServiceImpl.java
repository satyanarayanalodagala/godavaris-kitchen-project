package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.RestaurantNameRequest;
import com.godavariskitchen.dto.response.RestaurantNameResponse;
import com.godavariskitchen.entity.RestaurantName;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.RestaurantNameRepository;
import com.godavariskitchen.service.RestaurantNameService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RestaurantNameServiceImpl
        implements RestaurantNameService {

    private final RestaurantNameRepository restaurantNameRepository;

    // ==========================================
    // GET ACTIVE RESTAURANT NAME
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public RestaurantNameResponse getActiveRestaurantName() {

        RestaurantName restaurantName =
                restaurantNameRepository
                        .findByActiveTrue()
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Active restaurant name not found"
                                ));

        return RestaurantNameResponse
                .fromEntity(restaurantName);
    }

    // ==========================================
    // GET RESTAURANT NAME BY ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public RestaurantNameResponse getRestaurantNameById(
            Long id) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "Restaurant name ID cannot be null"
            );
        }

        RestaurantName restaurantName =
                restaurantNameRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Restaurant name not found"
                                ));

        return RestaurantNameResponse
                .fromEntity(restaurantName);
    }

    // ==========================================
    // CREATE RESTAURANT NAME
    // ==========================================

    @Override
    @Transactional
    public RestaurantNameResponse createRestaurantName(
            RestaurantNameRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Restaurant name request cannot be null"
            );
        }

        if (request.getName() == null ||
                request.getName().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Restaurant name cannot be empty"
            );
        }

        /*
         * Only one active restaurant name should exist.
         */
        if (Boolean.TRUE.equals(request.getActive())) {

            restaurantNameRepository
                    .findByActiveTrue()
                    .ifPresent(existing -> {
                        throw new IllegalArgumentException(
                                "An active restaurant name already exists"
                        );
                    });
        }

        LocalDateTime now = LocalDateTime.now();

        Boolean active =
                request.getActive() != null
                        ? request.getActive()
                        : true;

        /*
         * If active was not explicitly supplied,
         * default to true.
         */
        if (Boolean.TRUE.equals(active)) {

            restaurantNameRepository
                    .findByActiveTrue()
                    .ifPresent(existing -> {
                        throw new IllegalArgumentException(
                                "An active restaurant name already exists"
                        );
                    });
        }

        RestaurantName restaurantName =
                RestaurantName.builder()
                        .name(request.getName().trim())
                        .active(active)
                        .createdAt(now)
                        .updatedAt(now)
                        .build();

        RestaurantName savedRestaurantName =
                restaurantNameRepository.save(
                        restaurantName
                );

        return RestaurantNameResponse
                .fromEntity(savedRestaurantName);
    }

    // ==========================================
    // UPDATE RESTAURANT NAME
    // ==========================================

    @Override
    @Transactional
    public RestaurantNameResponse updateRestaurantName(
            Long id,
            RestaurantNameRequest request) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "Restaurant name ID cannot be null"
            );
        }

        if (request == null) {
            throw new IllegalArgumentException(
                    "Restaurant name request cannot be null"
            );
        }

        if (request.getName() == null ||
                request.getName().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Restaurant name cannot be empty"
            );
        }

        RestaurantName restaurantName =
                restaurantNameRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Restaurant name not found"
                                ));

        /*
         * If changing this record to active,
         * make sure another active record does not exist.
         */
        if (Boolean.TRUE.equals(request.getActive())
                && !Boolean.TRUE.equals(
                        restaurantName.getActive())) {

            restaurantNameRepository
                    .findByActiveTrue()
                    .ifPresent(existing -> {
                        if (!existing.getId().equals(id)) {
                            throw new IllegalArgumentException(
                                    "Another active restaurant name already exists"
                            );
                        }
                    });
        }

        restaurantName.setName(
                request.getName().trim()
        );

        if (request.getActive() != null) {
            restaurantName.setActive(
                    request.getActive()
            );
        }

        restaurantName.setUpdatedAt(
                LocalDateTime.now()
        );

        RestaurantName updatedRestaurantName =
                restaurantNameRepository.save(
                        restaurantName
                );

        return RestaurantNameResponse
                .fromEntity(updatedRestaurantName);
    }

    // ==========================================
    // ACTIVATE RESTAURANT NAME
    // ==========================================

    @Override
    @Transactional
    public RestaurantNameResponse activateRestaurantName(
            Long id) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "Restaurant name ID cannot be null"
            );
        }

        RestaurantName restaurantName =
                restaurantNameRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Restaurant name not found"
                                ));

        if (Boolean.TRUE.equals(
                restaurantName.getActive())) {

            throw new IllegalArgumentException(
                    "Restaurant name is already active"
            );
        }

        restaurantNameRepository
                .findByActiveTrue()
                .ifPresent(existing -> {
                    throw new IllegalArgumentException(
                            "Another active restaurant name already exists"
                    );
                });

        restaurantName.setActive(true);

        restaurantName.setUpdatedAt(
                LocalDateTime.now()
        );

        RestaurantName activatedRestaurantName =
                restaurantNameRepository.save(
                        restaurantName
                );

        return RestaurantNameResponse
                .fromEntity(activatedRestaurantName);
    }

    // ==========================================
    // DEACTIVATE RESTAURANT NAME
    // ==========================================

    @Override
    @Transactional
    public RestaurantNameResponse deactivateRestaurantName(
            Long id) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "Restaurant name ID cannot be null"
            );
        }

        RestaurantName restaurantName =
                restaurantNameRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Restaurant name not found"
                                ));

        if (Boolean.FALSE.equals(
                restaurantName.getActive())) {

            throw new IllegalArgumentException(
                    "Restaurant name is already inactive"
            );
        }

        restaurantName.setActive(false);

        restaurantName.setUpdatedAt(
                LocalDateTime.now()
        );

        RestaurantName deactivatedRestaurantName =
                restaurantNameRepository.save(
                        restaurantName
                );

        return RestaurantNameResponse
                .fromEntity(deactivatedRestaurantName);
    }

    // ==========================================
    // DELETE RESTAURANT NAME
    // ==========================================

    @Override
    @Transactional
    public void deleteRestaurantName(
            Long id) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "Restaurant name ID cannot be null"
            );
        }

        RestaurantName restaurantName =
                restaurantNameRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Restaurant name not found"
                                ));

        restaurantNameRepository.delete(
                restaurantName
        );
    }
}