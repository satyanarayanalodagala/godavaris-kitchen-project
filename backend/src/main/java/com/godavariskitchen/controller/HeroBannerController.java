package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.HeroBannerRequest;
import com.godavariskitchen.dto.response.HeroBannerResponse;
import com.godavariskitchen.service.HeroBannerService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/hero-banners")
@RequiredArgsConstructor
public class HeroBannerController {

    private final HeroBannerService heroBannerService;

    // ==========================================
    // GET ACTIVE HERO BANNERS
    // PUBLIC
    // ==========================================

    @GetMapping
    public ResponseEntity<List<HeroBannerResponse>>
            getActiveBanners() {

        return ResponseEntity.ok(
                heroBannerService.getActiveBanners()
        );
    }

    // ==========================================
    // GET ALL HERO BANNERS
    // ADMIN
    // ==========================================

    @GetMapping("/all")
    public ResponseEntity<List<HeroBannerResponse>>
            getAllBanners() {

        return ResponseEntity.ok(
                heroBannerService.getAllBanners()
        );
    }

    // ==========================================
    // GET BANNER BY ID
    // ==========================================

    @GetMapping("/{id}")
    public ResponseEntity<HeroBannerResponse>
            getBannerById(
                    @PathVariable Long id) {

        return ResponseEntity.ok(
                heroBannerService.getBannerById(id)
        );
    }

    // ==========================================
    // CREATE HERO BANNER
    // ADMIN
    // ==========================================

    @PostMapping
    public ResponseEntity<HeroBannerResponse>
            createBanner(
                    @Valid
                    @RequestBody
                    HeroBannerRequest request) {

        HeroBannerResponse response =
                heroBannerService.createBanner(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // ==========================================
    // UPDATE HERO BANNER
    // ADMIN
    // ==========================================

    @PutMapping("/{id}")
    public ResponseEntity<HeroBannerResponse>
            updateBanner(
                    @PathVariable Long id,
                    @Valid
                    @RequestBody
                    HeroBannerRequest request) {

        return ResponseEntity.ok(
                heroBannerService.updateBanner(
                        id,
                        request
                )
        );
    }

    // ==========================================
    // DELETE HERO BANNER
    // ADMIN
    // ==========================================

    @DeleteMapping("/{id}")
    public ResponseEntity<Void>
            deleteBanner(
                    @PathVariable Long id) {

        heroBannerService.deleteBanner(id);

        return ResponseEntity.noContent().build();
    }
}