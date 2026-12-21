package com.godavariskitchen.service;

import java.time.LocalDate;
import java.util.List;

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

public interface RestaurantCmsService {

    // #277: About Restaurant
    AboutInfoResponse getAboutInfo();
    AboutInfoResponse updateAboutInfo(AboutInfoUpdateRequest request);

    // #278: Homepage Banner
    List<BannerResponse> getActiveBanners(LocalDate date);
    List<BannerResponse> getAllBanners();
    BannerResponse createBanner(BannerRequest request);
    BannerResponse updateBanner(Long id, BannerRequest request);
    void deleteBanner(Long id);

    // #279: Gallery
    List<GalleryItemResponse> getGalleryItems(GalleryCategory category, boolean includeInactive);
    GalleryItemResponse createGalleryItem(GalleryItemRequest request);
    GalleryItemResponse updateGalleryItem(Long id, GalleryItemRequest request);
    void deleteGalleryItem(Long id);

    // #280: Chef Profiles
    List<ChefProfileResponse> getChefProfiles(boolean includeInactive);
    ChefProfileResponse createChefProfile(ChefProfileRequest request);
    ChefProfileResponse updateChefProfile(Long id, ChefProfileRequest request);
    void deleteChefProfile(Long id);

    // #281: Contact Information
    ContactInfoResponse getContactInfo();
    ContactInfoResponse updateContactInfo(ContactInfoUpdateRequest request);

    // #282: Social Media
    List<SocialMediaResponse> getSocialMediaLinks(boolean includeInactive);
    SocialMediaResponse createSocialMediaLink(SocialMediaRequest request);
    SocialMediaResponse updateSocialMediaLink(Long id, SocialMediaRequest request);
    void deleteSocialMediaLink(Long id);

    // #283: FAQ
    List<FaqResponse> getFaqs(String category, boolean includeInactive);
    FaqResponse createFaq(FaqRequest request);
    FaqResponse updateFaq(Long id, FaqRequest request);
    void deleteFaq(Long id);

    // #284: Privacy Policy
    LegalDocumentResponse getPrivacyPolicy();
    LegalDocumentResponse upsertPrivacyPolicy(LegalDocumentRequest request);

    // #285: Terms & Conditions
    LegalDocumentResponse getTermsAndConditions();
    LegalDocumentResponse upsertTermsAndConditions(LegalDocumentRequest request);

    // #286: Opening Hours
    List<OpeningHoursResponse> getOpeningHours();
    List<OpeningHoursResponse> upsertOpeningHours(List<OpeningHoursRequest> slots);

    // #287: Holiday Calendar
    List<HolidayResponse> getHolidays(LocalDate fromDate, boolean includeInactive);
    HolidayResponse createHoliday(HolidayRequest request);
    HolidayResponse updateHoliday(Long id, HolidayRequest request);
    void deleteHoliday(Long id);

    // #288: Restaurant Information
    RestaurantInfoResponse getRestaurantInfo();
    RestaurantInfoResponse updateRestaurantInfo(RestaurantInfoUpdateRequest request);
}