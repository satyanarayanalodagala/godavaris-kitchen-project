
package com.godavariskitchen.service.impl;

import com.godavariskitchen.dto.request.GoogleMapRequest;
import com.godavariskitchen.dto.response.GoogleMapResponse;
import com.godavariskitchen.entity.GoogleMap;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.GoogleMapRepository;
import com.godavariskitchen.service.GoogleMapService;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GoogleMapServiceImpl implements GoogleMapService {

    private final GoogleMapRepository googleMapRepository;

    public GoogleMapServiceImpl(GoogleMapRepository googleMapRepository) {
        this.googleMapRepository = googleMapRepository;
    }

    @Override
    public GoogleMapResponse createGoogleMap(GoogleMapRequest request) {
        GoogleMap googleMap = new GoogleMap();

        googleMap.setLocationName(request.getLocationName());
        googleMap.setAddress(request.getAddress());
        googleMap.setGoogleMapsUrl(request.getGoogleMapsUrl());
        googleMap.setLatitude(request.getLatitude());
        googleMap.setLongitude(request.getLongitude());
        googleMap.setActive(
                request.getActive() == null ? true : request.getActive());

        GoogleMap savedGoogleMap = googleMapRepository.save(googleMap);

        return GoogleMapResponse.fromEntity(savedGoogleMap);
    }

    @Override
    public List<GoogleMapResponse> getAllGoogleMaps() {
        return googleMapRepository.findAll()
                .stream()
                .map(GoogleMapResponse::fromEntity)
                .toList();
    }

    @Override
    public List<GoogleMapResponse> getActiveGoogleMaps() {
        return googleMapRepository.findByActiveTrue()
                .stream()
                .map(GoogleMapResponse::fromEntity)
                .toList();
    }

    @Override
    public GoogleMapResponse getGoogleMapById(Long id) {
        GoogleMap googleMap = googleMapRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Google Map not found with ID: " + id));

        return GoogleMapResponse.fromEntity(googleMap);
    }

    @Override
    public GoogleMapResponse updateGoogleMap(
            Long id,
            GoogleMapRequest request) {

        GoogleMap googleMap = googleMapRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Google Map not found with ID: " + id));

        googleMap.setLocationName(request.getLocationName());
        googleMap.setAddress(request.getAddress());
        googleMap.setGoogleMapsUrl(request.getGoogleMapsUrl());
        googleMap.setLatitude(request.getLatitude());
        googleMap.setLongitude(request.getLongitude());

        if (request.getActive() != null) {
            googleMap.setActive(request.getActive());
        }

        GoogleMap updatedGoogleMap = googleMapRepository.save(googleMap);

        return GoogleMapResponse.fromEntity(updatedGoogleMap);
    }

    @Override
    public void deleteGoogleMap(Long id) {
        GoogleMap googleMap = googleMapRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Google Map not found with ID: " + id));

        googleMapRepository.delete(googleMap);
    }
}
