package com.godavariskitchen.controller;

import com.godavariskitchen.dto.request.CustomerAddressRequest;
import com.godavariskitchen.dto.request.UpdateAddressRequest;
import com.godavariskitchen.dto.response.CustomerAddressResponse;
import com.godavariskitchen.service.CustomerAddressService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customer/addresses")
@RequiredArgsConstructor
public class CustomerAddressController {

    private final CustomerAddressService customerAddressService;

    // ==========================================
    // ADD ADDRESS
    // ==========================================

    @PostMapping
    public ResponseEntity<CustomerAddressResponse> addAddress(
            @Valid @RequestBody CustomerAddressRequest request,
            Authentication authentication) {

        CustomerAddressResponse response =
                customerAddressService.addAddress(
                        authentication.getName(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // ==========================================
    // GET ALL ADDRESSES
    // ==========================================

    @GetMapping
    public ResponseEntity<List<CustomerAddressResponse>> getAddresses(
            Authentication authentication) {

        return ResponseEntity.ok(
                customerAddressService.getAddresses(
                        authentication.getName()
                )
        );
    }

    // ==========================================
    // GET ADDRESS BY ID
    // ==========================================

    @GetMapping("/{addressId}")
    public ResponseEntity<CustomerAddressResponse> getAddress(
            @PathVariable Long addressId,
            Authentication authentication) {

        return ResponseEntity.ok(
                customerAddressService.getAddress(
                        authentication.getName(),
                        addressId
                )
        );
    }

    // ==========================================
    // UPDATE ADDRESS
    // ==========================================

    @PutMapping("/{addressId}")
    public ResponseEntity<CustomerAddressResponse> updateAddress(
            @PathVariable Long addressId,
            @Valid @RequestBody UpdateAddressRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
                customerAddressService.updateAddress(
                        authentication.getName(),
                        addressId,
                        request
                )
        );
    }

    // ==========================================
    // DELETE ADDRESS
    // ==========================================

    @DeleteMapping("/{addressId}")
    public ResponseEntity<Void> deleteAddress(
            @PathVariable Long addressId,
            Authentication authentication) {

        customerAddressService.deleteAddress(
                authentication.getName(),
                addressId
        );

        return ResponseEntity
                .noContent()
                .build();
    }

    // ==========================================
    // SET DEFAULT ADDRESS
    // ==========================================

    @PatchMapping("/{addressId}/default")
    public ResponseEntity<CustomerAddressResponse> setDefaultAddress(
            @PathVariable Long addressId,
            Authentication authentication) {

        return ResponseEntity.ok(
                customerAddressService.setDefaultAddress(
                        authentication.getName(),
                        addressId
                )
        );
    }
}