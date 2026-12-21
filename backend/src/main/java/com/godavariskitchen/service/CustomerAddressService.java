package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.CustomerAddressRequest;
import com.godavariskitchen.dto.request.UpdateAddressRequest;
import com.godavariskitchen.dto.response.CustomerAddressResponse;

import java.util.List;

public interface CustomerAddressService {

    // ==========================================
    // ADD ADDRESS
    // ==========================================

    CustomerAddressResponse addAddress(
            String email,
            CustomerAddressRequest request
    );

    // ==========================================
    // GET ALL ADDRESSES
    // ==========================================

    List<CustomerAddressResponse> getAddresses(
            String email
    );

    // ==========================================
    // GET ADDRESS BY ID
    // ==========================================

    CustomerAddressResponse getAddress(
            String email,
            Long addressId
    );

    // ==========================================
    // UPDATE ADDRESS
    // ==========================================

    CustomerAddressResponse updateAddress(
            String email,
            Long addressId,
            UpdateAddressRequest request
    );

    // ==========================================
    // DELETE ADDRESS
    // ==========================================

    void deleteAddress(
            String email,
            Long addressId
    );

    // ==========================================
    // SET DEFAULT ADDRESS
    // ==========================================

    CustomerAddressResponse setDefaultAddress(
            String email,
            Long addressId
    );
}