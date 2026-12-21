package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.HeroBannerRequest;
import com.godavariskitchen.dto.response.HeroBannerResponse;
import com.godavariskitchen.entity.HeroBanner;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.HeroBannerRepository;
import com.godavariskitchen.service.HeroBannerService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class HeroBannerServiceImpl
        implements HeroBannerService {

    private final HeroBannerRepository heroBannerRepository;

    // ==========================================
    // GET ACTIVE BANNERS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<HeroBannerResponse> getActiveBanners() {

        return heroBannerRepository
                .findByActiveTrueOrderByDisplayOrderAsc()
                .stream()
                .map(HeroBannerResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // GET ALL BANNERS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<HeroBannerResponse> getAllBanners() {

        return heroBannerRepository
                .findAllByOrderByDisplayOrderAsc()
                .stream()
                .map(HeroBannerResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // GET BANNER BY ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public HeroBannerResponse getBannerById(Long id) {

        HeroBanner banner =
                heroBannerRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Hero banner not found with id: " + id
                                ));

        return HeroBannerResponse.fromEntity(banner);
    }

    // ==========================================
    // CREATE BANNER
    // ==========================================

    @Override
    @Transactional
    public HeroBannerResponse createBanner(
            HeroBannerRequest request) {

        validateRequest(request);

        LocalDateTime now = LocalDateTime.now();

        HeroBanner banner = HeroBanner.builder()
                .title(request.getTitle())
                .subtitle(request.getSubtitle())
                .imageUrl(request.getImageUrl())
                .buttonText(request.getButtonText())
                .buttonLink(request.getButtonLink())
                .displayOrder(
                        request.getDisplayOrder() != null
                                ? request.getDisplayOrder()
                                : 1
                )
                .active(
                        request.getActive() != null
                                ? request.getActive()
                                : true
                )
                .createdAt(now)
                .updatedAt(now)
                .build();

        HeroBanner savedBanner =
                heroBannerRepository.save(banner);

        return HeroBannerResponse.fromEntity(savedBanner);
    }

    // ==========================================
    // UPDATE BANNER
    // ==========================================

    @Override
    @Transactional
    public HeroBannerResponse updateBanner(
            Long id,
            HeroBannerRequest request) {

        validateRequest(request);

        HeroBanner banner =
                heroBannerRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Hero banner not found with id: " + id
                                ));

        banner.setTitle(request.getTitle());
        banner.setSubtitle(request.getSubtitle());
        banner.setImageUrl(request.getImageUrl());
        banner.setButtonText(request.getButtonText());
        banner.setButtonLink(request.getButtonLink());

        if (request.getDisplayOrder() != null) {
            banner.setDisplayOrder(
                    request.getDisplayOrder()
            );
        }

        if (request.getActive() != null) {
            banner.setActive(
                    request.getActive()
            );
        }

        banner.setUpdatedAt(
                LocalDateTime.now()
        );

        HeroBanner updatedBanner =
                heroBannerRepository.save(banner);

        return HeroBannerResponse.fromEntity(updatedBanner);
    }

    // ==========================================
    // DELETE BANNER
    // ==========================================

    @Override
    @Transactional
    public void deleteBanner(Long id) {

        HeroBanner banner =
                heroBannerRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Hero banner not found with id: " + id
                                ));

        heroBannerRepository.delete(banner);
    }

    // ==========================================
    // REQUEST VALIDATION
    // ==========================================

    private void validateRequest(
            HeroBannerRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Hero banner request cannot be null"
            );
        }

        if (request.getTitle() == null ||
                request.getTitle().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Hero banner title cannot be empty"
            );
        }

        if (request.getImageUrl() == null ||
                request.getImageUrl().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Hero banner image URL cannot be empty"
            );
        }
    }
}