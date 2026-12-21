package com.godavariskitchen.service;

import java.util.List;

import com.godavariskitchen.dto.request.HeroBannerRequest;
import com.godavariskitchen.dto.response.HeroBannerResponse;

public interface HeroBannerService {

    // ==========================================
    // GET ACTIVE HERO BANNERS
    // ==========================================

    List<HeroBannerResponse> getActiveBanners();

    // ==========================================
    // GET ALL HERO BANNERS
    // ==========================================

    List<HeroBannerResponse> getAllBanners();

    // ==========================================
    // GET HERO BANNER BY ID
    // ==========================================

    HeroBannerResponse getBannerById(Long id);

    // ==========================================
    // CREATE HERO BANNER
    // ==========================================

    HeroBannerResponse createBanner(
            HeroBannerRequest request
    );

    // ==========================================
    // UPDATE HERO BANNER
    // ==========================================

    HeroBannerResponse updateBanner(
            Long id,
            HeroBannerRequest request
    );

    // ==========================================
    // DELETE HERO BANNER
    // ==========================================

    void deleteBanner(Long id);
}