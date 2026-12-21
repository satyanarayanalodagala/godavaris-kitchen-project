
package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.RestaurantStoryRequest;
import com.godavariskitchen.dto.response.RestaurantStoryResponse;

import java.util.List;

public interface RestaurantStoryService {

    RestaurantStoryResponse createRestaurantStory(
            RestaurantStoryRequest request);

    List<RestaurantStoryResponse> getAllRestaurantStories();

    List<RestaurantStoryResponse> getActiveRestaurantStories();

    RestaurantStoryResponse getRestaurantStoryById(Long id);

    RestaurantStoryResponse updateRestaurantStory(
            Long id,
            RestaurantStoryRequest request);

    void deleteRestaurantStory(Long id);
}
