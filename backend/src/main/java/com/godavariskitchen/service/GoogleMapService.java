
package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.GoogleMapRequest;
import com.godavariskitchen.dto.response.GoogleMapResponse;

import java.util.List;

public interface GoogleMapService {

    GoogleMapResponse createGoogleMap(GoogleMapRequest request);

    List<GoogleMapResponse> getAllGoogleMaps();

    List<GoogleMapResponse> getActiveGoogleMaps();

    GoogleMapResponse getGoogleMapById(Long id);

    GoogleMapResponse updateGoogleMap(Long id, GoogleMapRequest request);

    void deleteGoogleMap(Long id);
}
