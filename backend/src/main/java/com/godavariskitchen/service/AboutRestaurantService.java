
package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.AboutRestaurantRequest;
import com.godavariskitchen.dto.response.AboutRestaurantResponse;

import java.util.List;

public interface AboutRestaurantService {

    AboutRestaurantResponse createAboutRestaurant(
            AboutRestaurantRequest request);

    List<AboutRestaurantResponse> getAllAboutRestaurants();

    List<AboutRestaurantResponse> getActiveAboutRestaurants();

    AboutRestaurantResponse getAboutRestaurantById(Long id);

    AboutRestaurantResponse updateAboutRestaurant(
            Long id,
            AboutRestaurantRequest request);

    void deleteAboutRestaurant(Long id);
}
