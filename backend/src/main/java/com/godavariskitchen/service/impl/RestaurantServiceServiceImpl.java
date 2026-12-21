
package com.godavariskitchen.service.impl;

import com.godavariskitchen.dto.request.RestaurantServiceRequest;
import com.godavariskitchen.dto.response.RestaurantServiceResponse;
import com.godavariskitchen.entity.RestaurantService;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.RestaurantServiceRepository;
import com.godavariskitchen.service.RestaurantServiceService;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RestaurantServiceServiceImpl
        implements RestaurantServiceService {

    private final RestaurantServiceRepository serviceRepository;

    public RestaurantServiceServiceImpl(
            RestaurantServiceRepository serviceRepository) {
        this.serviceRepository = serviceRepository;
    }

    @Override
    public RestaurantServiceResponse createService(
            RestaurantServiceRequest request) {

        RestaurantService restaurantService = new RestaurantService();

        restaurantService.setName(request.getName());
        restaurantService.setDescription(request.getDescription());
        restaurantService.setImageUrl(request.getImageUrl());
        restaurantService.setActive(
                request.getActive() == null ? true : request.getActive());

        RestaurantService savedService =
                serviceRepository.save(restaurantService);

        return RestaurantServiceResponse.fromEntity(savedService);
    }

    @Override
    public List<RestaurantServiceResponse> getAllServices() {
        return serviceRepository.findAll()
                .stream()
                .map(RestaurantServiceResponse::fromEntity)
                .toList();
    }

    @Override
    public List<RestaurantServiceResponse> getActiveServices() {
        return serviceRepository.findByActiveTrueOrderByCreatedAtDesc()
                .stream()
                .map(RestaurantServiceResponse::fromEntity)
                .toList();
    }

    @Override
    public RestaurantServiceResponse getServiceById(Long id) {
        RestaurantService restaurantService =
                serviceRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Restaurant Service not found with ID: " + id));

        return RestaurantServiceResponse.fromEntity(restaurantService);
    }

    @Override
    public RestaurantServiceResponse updateService(
            Long id,
            RestaurantServiceRequest request) {

        RestaurantService restaurantService =
                serviceRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Restaurant Service not found with ID: " + id));

        restaurantService.setName(request.getName());
        restaurantService.setDescription(request.getDescription());
        restaurantService.setImageUrl(request.getImageUrl());

        if (request.getActive() != null) {
            restaurantService.setActive(request.getActive());
        }

        RestaurantService updatedService =
                serviceRepository.save(restaurantService);

        return RestaurantServiceResponse.fromEntity(updatedService);
    }

    @Override
    public void deleteService(Long id) {
        RestaurantService restaurantService =
                serviceRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Restaurant Service not found with ID: " + id));

        serviceRepository.delete(restaurantService);
    }
}
