package com.godavariskitchen.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.AboutInfoUpdateRequest;
import com.godavariskitchen.dto.request.BannerRequest;
import com.godavariskitchen.dto.request.ChefProfileRequest;
import com.godavariskitchen.dto.request.ContactInfoUpdateRequest;
import com.godavariskitchen.dto.request.FaqRequest;
import com.godavariskitchen.dto.request.GalleryItemRequest;
import com.godavariskitchen.dto.request.HolidayRequest;
import com.godavariskitchen.dto.request.LegalDocumentRequest;
import com.godavariskitchen.dto.request.OpeningHoursRequest;
import com.godavariskitchen.dto.request.RestaurantInfoUpdateRequest;
import com.godavariskitchen.dto.request.SocialMediaRequest;
import com.godavariskitchen.dto.response.AboutInfoResponse;
import com.godavariskitchen.dto.response.BannerResponse;
import com.godavariskitchen.dto.response.ChefProfileResponse;
import com.godavariskitchen.dto.response.ContactInfoResponse;
import com.godavariskitchen.dto.response.FaqResponse;
import com.godavariskitchen.dto.response.GalleryItemResponse;
import com.godavariskitchen.dto.response.HolidayResponse;
import com.godavariskitchen.dto.response.LegalDocumentResponse;
import com.godavariskitchen.dto.response.OpeningHoursResponse;
import com.godavariskitchen.dto.response.RestaurantInfoResponse;
import com.godavariskitchen.dto.response.SocialMediaResponse;
import com.godavariskitchen.enums.GalleryCategory;
import com.godavariskitchen.service.RestaurantCmsService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class RestaurantCmsController {

    private final RestaurantCmsService restaurantCmsService;

    // --- #277: About Restaurant ---
    @GetMapping("/api/cms/about")
    public ResponseEntity<AboutInfoResponse> getAboutInfo() {
        return ResponseEntity.ok(restaurantCmsService.getAboutInfo());
    }

    @PutMapping("/api/admin/cms/about")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<AboutInfoResponse> updateAboutInfo(
            @RequestBody AboutInfoUpdateRequest request) {
        return ResponseEntity.ok(restaurantCmsService.updateAboutInfo(request));
    }

    // --- #278: Homepage Banner ---
    @GetMapping("/api/cms/banners")
    public ResponseEntity<List<BannerResponse>> getActiveBanners(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(restaurantCmsService.getActiveBanners(date));
    }

    @GetMapping("/api/admin/cms/banners")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<List<BannerResponse>> getAllBanners() {
        return ResponseEntity.ok(restaurantCmsService.getAllBanners());
    }

    @PostMapping("/api/admin/cms/banners")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<BannerResponse> createBanner(
            @Valid @RequestBody BannerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(restaurantCmsService.createBanner(request));
    }

    @PutMapping("/api/admin/cms/banners/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<BannerResponse> updateBanner(
            @PathVariable Long id,
            @Valid @RequestBody BannerRequest request) {
        return ResponseEntity.ok(restaurantCmsService.updateBanner(id, request));
    }

    @DeleteMapping("/api/admin/cms/banners/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Void> deleteBanner(@PathVariable Long id) {
        restaurantCmsService.deleteBanner(id);
        return ResponseEntity.noContent().build();
    }

    // --- #279: Gallery ---
    @GetMapping("/api/cms/gallery")
    public ResponseEntity<List<GalleryItemResponse>> getPublicGallery(
            @RequestParam(required = false) GalleryCategory category) {
        return ResponseEntity.ok(restaurantCmsService.getGalleryItems(category, false));
    }

    @GetMapping("/api/admin/cms/gallery")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<List<GalleryItemResponse>> getAllGallery(
            @RequestParam(required = false) GalleryCategory category) {
        return ResponseEntity.ok(restaurantCmsService.getGalleryItems(category, true));
    }

    @PostMapping("/api/admin/cms/gallery")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<GalleryItemResponse> createGalleryItem(
            @Valid @RequestBody GalleryItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(restaurantCmsService.createGalleryItem(request));
    }

    @PutMapping("/api/admin/cms/gallery/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<GalleryItemResponse> updateGalleryItem(
            @PathVariable Long id,
            @Valid @RequestBody GalleryItemRequest request) {
        return ResponseEntity.ok(restaurantCmsService.updateGalleryItem(id, request));
    }

    @DeleteMapping("/api/admin/cms/gallery/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Void> deleteGalleryItem(@PathVariable Long id) {
        restaurantCmsService.deleteGalleryItem(id);
        return ResponseEntity.noContent().build();
    }

    // --- #280: Chef Profiles ---
    @GetMapping("/api/cms/chefs")
    public ResponseEntity<List<ChefProfileResponse>> getPublicChefs() {
        return ResponseEntity.ok(restaurantCmsService.getChefProfiles(false));
    }

    @GetMapping("/api/admin/cms/chefs")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<List<ChefProfileResponse>> getAllChefs() {
        return ResponseEntity.ok(restaurantCmsService.getChefProfiles(true));
    }

    @PostMapping("/api/admin/cms/chefs")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ChefProfileResponse> createChefProfile(
            @Valid @RequestBody ChefProfileRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(restaurantCmsService.createChefProfile(request));
    }

    @PutMapping("/api/admin/cms/chefs/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ChefProfileResponse> updateChefProfile(
            @PathVariable Long id,
            @Valid @RequestBody ChefProfileRequest request) {
        return ResponseEntity.ok(restaurantCmsService.updateChefProfile(id, request));
    }

    @DeleteMapping("/api/admin/cms/chefs/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Void> deleteChefProfile(@PathVariable Long id) {
        restaurantCmsService.deleteChefProfile(id);
        return ResponseEntity.noContent().build();
    }

    // --- #281: Contact Information ---
    @GetMapping("/api/cms/contact")
    public ResponseEntity<ContactInfoResponse> getContactInfo() {
        return ResponseEntity.ok(restaurantCmsService.getContactInfo());
    }

    @PutMapping("/api/admin/cms/contact")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ContactInfoResponse> updateContactInfo(
            @RequestBody ContactInfoUpdateRequest request) {
        return ResponseEntity.ok(restaurantCmsService.updateContactInfo(request));
    }

    // --- #282: Social Media ---
    @GetMapping("/api/cms/social-media")
    public ResponseEntity<List<SocialMediaResponse>> getPublicSocialMedia() {
        return ResponseEntity.ok(restaurantCmsService.getSocialMediaLinks(false));
    }

    @GetMapping("/api/admin/cms/social-media")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<List<SocialMediaResponse>> getAllSocialMedia() {
        return ResponseEntity.ok(restaurantCmsService.getSocialMediaLinks(true));
    }

    @PostMapping("/api/admin/cms/social-media")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<SocialMediaResponse> createSocialMediaLink(
            @Valid @RequestBody SocialMediaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(restaurantCmsService.createSocialMediaLink(request));
    }

    @PutMapping("/api/admin/cms/social-media/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<SocialMediaResponse> updateSocialMediaLink(
            @PathVariable Long id,
            @Valid @RequestBody SocialMediaRequest request) {
        return ResponseEntity.ok(restaurantCmsService.updateSocialMediaLink(id, request));
    }

    @DeleteMapping("/api/admin/cms/social-media/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Void> deleteSocialMediaLink(@PathVariable Long id) {
        restaurantCmsService.deleteSocialMediaLink(id);
        return ResponseEntity.noContent().build();
    }

    // --- #283: FAQ ---
    @GetMapping("/api/cms/faqs")
    public ResponseEntity<List<FaqResponse>> getPublicFaqs(
            @RequestParam(required = false) String category) {
        return ResponseEntity.ok(restaurantCmsService.getFaqs(category, false));
    }

    @GetMapping("/api/admin/cms/faqs")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<List<FaqResponse>> getAllFaqs(
            @RequestParam(required = false) String category) {
        return ResponseEntity.ok(restaurantCmsService.getFaqs(category, true));
    }

    @PostMapping("/api/admin/cms/faqs")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<FaqResponse> createFaq(
            @Valid @RequestBody FaqRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(restaurantCmsService.createFaq(request));
    }

    @PutMapping("/api/admin/cms/faqs/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<FaqResponse> updateFaq(
            @PathVariable Long id,
            @Valid @RequestBody FaqRequest request) {
        return ResponseEntity.ok(restaurantCmsService.updateFaq(id, request));
    }

    @DeleteMapping("/api/admin/cms/faqs/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Void> deleteFaq(@PathVariable Long id) {
        restaurantCmsService.deleteFaq(id);
        return ResponseEntity.noContent().build();
    }

    // --- #284: Privacy Policy ---
    @GetMapping("/api/cms/privacy-policy")
    public ResponseEntity<LegalDocumentResponse> getPrivacyPolicy() {
        return ResponseEntity.ok(restaurantCmsService.getPrivacyPolicy());
    }

    @PutMapping("/api/admin/cms/privacy-policy")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<LegalDocumentResponse> upsertPrivacyPolicy(
            @Valid @RequestBody LegalDocumentRequest request) {
        return ResponseEntity.ok(restaurantCmsService.upsertPrivacyPolicy(request));
    }

    // --- #285: Terms & Conditions ---
    @GetMapping("/api/cms/terms-and-conditions")
    public ResponseEntity<LegalDocumentResponse> getTermsAndConditions() {
        return ResponseEntity.ok(restaurantCmsService.getTermsAndConditions());
    }

    @PutMapping("/api/admin/cms/terms-and-conditions")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<LegalDocumentResponse> upsertTermsAndConditions(
            @Valid @RequestBody LegalDocumentRequest request) {
        return ResponseEntity.ok(restaurantCmsService.upsertTermsAndConditions(request));
    }

    // --- #286: Opening Hours ---
    @GetMapping("/api/cms/opening-hours")
    public ResponseEntity<List<OpeningHoursResponse>> getOpeningHours() {
        return ResponseEntity.ok(restaurantCmsService.getOpeningHours());
    }

    @PutMapping("/api/admin/cms/opening-hours")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<List<OpeningHoursResponse>> upsertOpeningHours(
            @Valid @RequestBody List<OpeningHoursRequest> slots) {
        return ResponseEntity.ok(restaurantCmsService.upsertOpeningHours(slots));
    }

    // --- #287: Holiday Calendar ---
    @GetMapping("/api/cms/holidays")
    public ResponseEntity<List<HolidayResponse>> getPublicHolidays(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate) {
        return ResponseEntity.ok(restaurantCmsService.getHolidays(fromDate, false));
    }

    @GetMapping("/api/admin/cms/holidays")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<List<HolidayResponse>> getAllHolidays(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate) {
        return ResponseEntity.ok(restaurantCmsService.getHolidays(fromDate, true));
    }

    @PostMapping("/api/admin/cms/holidays")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<HolidayResponse> createHoliday(
            @Valid @RequestBody HolidayRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(restaurantCmsService.createHoliday(request));
    }

    @PutMapping("/api/admin/cms/holidays/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<HolidayResponse> updateHoliday(
            @PathVariable Long id,
            @Valid @RequestBody HolidayRequest request) {
        return ResponseEntity.ok(restaurantCmsService.updateHoliday(id, request));
    }

    @DeleteMapping("/api/admin/cms/holidays/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Void> deleteHoliday(@PathVariable Long id) {
        restaurantCmsService.deleteHoliday(id);
        return ResponseEntity.noContent().build();
    }

    // --- #288: Restaurant Information ---
    @GetMapping("/api/cms/restaurant-info")
    public ResponseEntity<RestaurantInfoResponse> getRestaurantInfo() {
        return ResponseEntity.ok(restaurantCmsService.getRestaurantInfo());
    }

    @PutMapping("/api/admin/cms/restaurant-info")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<RestaurantInfoResponse> updateRestaurantInfo(
            @RequestBody RestaurantInfoUpdateRequest request) {
        return ResponseEntity.ok(restaurantCmsService.updateRestaurantInfo(request));
    }
}