
package com.godavariskitchen.service.impl;

import com.godavariskitchen.service.RestaurantStoryService;
import com.godavariskitchen.dto.request.RestaurantStoryRequest;
import com.godavariskitchen.dto.response.RestaurantStoryResponse;
import com.godavariskitchen.entity.RestaurantStory;
import com.godavariskitchen.repository.RestaurantStoryRepository;
import com.godavariskitchen.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RestaurantStoryServiceImpl implements RestaurantStoryService {

    private final RestaurantStoryRepository restaurantStoryRepository;

    public RestaurantStoryServiceImpl(
            RestaurantStoryRepository restaurantStoryRepository) {
        this.restaurantStoryRepository = restaurantStoryRepository;
    }

    @Override
    public RestaurantStoryResponse createRestaurantStory(
            RestaurantStoryRequest request) {

        RestaurantStory story = new RestaurantStory();
        story.setTitle(request.getTitle());
        story.setContent(request.getContent());
        story.setImageUrl(request.getImageUrl());
        story.setActive(
                request.getActive() != null ? request.getActive() : true);

        RestaurantStory savedStory = restaurantStoryRepository.save(story);

        return RestaurantStoryResponse.fromEntity(savedStory);
    }

    @Override
    public List<RestaurantStoryResponse> getAllRestaurantStories() {
        return restaurantStoryRepository.findAll()
                .stream()
                .map(RestaurantStoryResponse::fromEntity)
                .toList();
    }

    @Override
    public List<RestaurantStoryResponse> getActiveRestaurantStories() {
        return restaurantStoryRepository
                .findByActiveTrueOrderByCreatedAtDesc()
                .stream()
                .map(RestaurantStoryResponse::fromEntity)
                .toList();
    }

    @Override
    public RestaurantStoryResponse getRestaurantStoryById(Long id) {
        RestaurantStory story = restaurantStoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Restaurant Story not found with ID: " + id));

        return RestaurantStoryResponse.fromEntity(story);
    }

    @Override
    public RestaurantStoryResponse updateRestaurantStory(
            Long id, RestaurantStoryRequest request) {

        RestaurantStory story = restaurantStoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Restaurant Story not found with ID: " + id));

        story.setTitle(request.getTitle());
        story.setContent(request.getContent());
        story.setImageUrl(request.getImageUrl());

        if (request.getActive() != null) {
            story.setActive(request.getActive());
        }

        RestaurantStory updatedStory =
                restaurantStoryRepository.save(story);

        return RestaurantStoryResponse.fromEntity(updatedStory);
    }

    @Override
    public void deleteRestaurantStory(Long id) {
        RestaurantStory story = restaurantStoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Restaurant Story not found with ID: " + id));

        restaurantStoryRepository.delete(story);
    }
}
