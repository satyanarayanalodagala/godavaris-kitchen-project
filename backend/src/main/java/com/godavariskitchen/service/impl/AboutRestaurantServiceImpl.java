
package com.godavariskitchen.service.impl;

import com.godavariskitchen.dto.request.AboutRestaurantRequest;
import com.godavariskitchen.dto.response.AboutRestaurantResponse;
import com.godavariskitchen.entity.AboutRestaurant;
import com.godavariskitchen.repository.AboutRestaurantRepository;
import com.godavariskitchen.service.AboutRestaurantService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class AboutRestaurantServiceImpl implements AboutRestaurantService {

    private final AboutRestaurantRepository aboutRestaurantRepository;

    public AboutRestaurantServiceImpl(
            AboutRestaurantRepository aboutRestaurantRepository) {
        this.aboutRestaurantRepository = aboutRestaurantRepository;
    }

    @Override
    public AboutRestaurantResponse createAboutRestaurant(
            AboutRestaurantRequest request) {

        AboutRestaurant entity = new AboutRestaurant();
        entity.setTitle(request.getTitle());
        entity.setDescription(request.getDescription());
        entity.setImageUrl(request.getImageUrl());
        entity.setActive(
                request.getActive() != null ? request.getActive() : true);

        AboutRestaurant saved =
                aboutRestaurantRepository.save(entity);

        return AboutRestaurantResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AboutRestaurantResponse> getAllAboutRestaurants() {
        return aboutRestaurantRepository.findAll()
                .stream()
                .map(AboutRestaurantResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AboutRestaurantResponse> getActiveAboutRestaurants() {
        return aboutRestaurantRepository.findByActiveTrueOrderByCreatedAtDesc()
                .stream()
                .map(AboutRestaurantResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AboutRestaurantResponse getAboutRestaurantById(Long id) {
        AboutRestaurant entity = aboutRestaurantRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "About Restaurant not found with ID: " + id));

        return AboutRestaurantResponse.fromEntity(entity);
    }

    @Override
    public AboutRestaurantResponse updateAboutRestaurant(
            Long id,
            AboutRestaurantRequest request) {

        AboutRestaurant entity = aboutRestaurantRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "About Restaurant not found with ID: " + id));

        entity.setTitle(request.getTitle());
        entity.setDescription(request.getDescription());
        entity.setImageUrl(request.getImageUrl());

        if (request.getActive() != null) {
            entity.setActive(request.getActive());
        }

        AboutRestaurant updated =
                aboutRestaurantRepository.save(entity);

        return AboutRestaurantResponse.fromEntity(updated);
    }

    @Override
    public void deleteAboutRestaurant(Long id) {
        AboutRestaurant entity = aboutRestaurantRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "About Restaurant not found with ID: " + id));

        aboutRestaurantRepository.delete(entity);
    }
}
