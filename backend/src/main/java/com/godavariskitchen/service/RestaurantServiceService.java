
package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.RestaurantServiceRequest;
import com.godavariskitchen.dto.response.RestaurantServiceResponse;

import java.util.List;

public interface RestaurantServiceService {

    RestaurantServiceResponse createService(
            RestaurantServiceRequest request);

    List<RestaurantServiceResponse> getAllServices();

    List<RestaurantServiceResponse> getActiveServices();

    RestaurantServiceResponse getServiceById(Long id);

    RestaurantServiceResponse updateService(
            Long id,
            RestaurantServiceRequest request);

    void deleteService(Long id);
}
