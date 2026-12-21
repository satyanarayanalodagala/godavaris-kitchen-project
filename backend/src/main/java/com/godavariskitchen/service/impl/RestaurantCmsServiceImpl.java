package com.godavariskitchen.service.impl;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
import com.godavariskitchen.entity.ChefProfile;
import com.godavariskitchen.entity.FaqItem;
import com.godavariskitchen.entity.GalleryItem;
import com.godavariskitchen.entity.HolidayEntry;
import com.godavariskitchen.entity.HomepageBanner;
import com.godavariskitchen.entity.LegalDocument;
import com.godavariskitchen.entity.OpeningHoursSlot;
import com.godavariskitchen.entity.RestaurantCmsConfig;
import com.godavariskitchen.entity.SocialMediaLink;
import com.godavariskitchen.enums.GalleryCategory;
import com.godavariskitchen.enums.HolidayType;
import com.godavariskitchen.enums.PolicyType;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.ChefProfileRepository;
import com.godavariskitchen.repository.FaqItemRepository;
import com.godavariskitchen.repository.GalleryItemRepository;
import com.godavariskitchen.repository.HolidayEntryRepository;
import com.godavariskitchen.repository.HomepageBannerRepository;
import com.godavariskitchen.repository.LegalDocumentRepository;
import com.godavariskitchen.repository.OpeningHoursRepository;
import com.godavariskitchen.repository.RestaurantCmsConfigRepository;
import com.godavariskitchen.repository.SocialMediaLinkRepository;
import com.godavariskitchen.service.RestaurantCmsService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class RestaurantCmsServiceImpl implements RestaurantCmsService {

    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");

    private static final List<DateTimeFormatter> TIME_12H_PARSERS = List.of(
            DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("h:mm:ss a", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.ENGLISH)
    );

    private final RestaurantCmsConfigRepository cmsConfigRepository;
    private final HomepageBannerRepository bannerRepository;
    private final GalleryItemRepository galleryItemRepository;
    private final ChefProfileRepository chefProfileRepository;
    private final SocialMediaLinkRepository socialMediaLinkRepository;
    private final FaqItemRepository faqItemRepository;
    private final LegalDocumentRepository legalDocumentRepository;
    private final OpeningHoursRepository openingHoursRepository;
    private final HolidayEntryRepository holidayEntryRepository;

    private LocalTime parse12HourTime(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ENGLISH);
        for (DateTimeFormatter fmt : TIME_12H_PARSERS) {
            try {
                return LocalTime.parse(normalized, fmt);
            } catch (Exception ignored) {
            }
        }
        throw new IllegalArgumentException("Time must be in 12-hour format (e.g. 11:30 AM): " + raw);
    }

    private OpeningHoursResponse toOpeningHours12h(OpeningHoursSlot slot) {
        return OpeningHoursResponse.fromEntity(slot);
    }

    private RestaurantCmsConfig buildDefaultConfig() {
        return RestaurantCmsConfig.builder()
                .restaurantName("Godavari's Kitchen")
                .tagline("Authentic Coastal Andhra Flavors & Modern Dining")
                .cuisineType("Andhra, South Indian & Tandoor")
                .fssaiNumber("13626012000489")
                .gstNumber("37AABCG4521K1Z5")
                .currencyCode("INR")
                .aboutTitle("Rooted in Godavari Traditions")
                .aboutStory("Godavari's Kitchen brings slow-simmered coastal spices, heirloom recipes, and warm hospitality together.")
                .missionStatement("Serve honest, freshly prepared meals made with authentic spices and transparent care.")
                .aboutImageUrl("https://images.godavariskitchen.com/cms/about-godavari.jpg")
                .establishedYear(2024)
                .primaryPhone("+91 863 224 8910")
                .secondaryPhone("+91 98480 51234")
                .contactEmail("hello@godavariskitchen.com")
                .supportEmail("support@godavariskitchen.com")
                .addressLine1("Plot 18, Arundalpet Main Road")
                .addressLine2("Near Gandhi Park")
                .city("Guntur")
                .state("Andhra Pradesh")
                .pincode("522002")
                .googleMapsUrl("https://maps.google.com/?q=Arundalpet,Guntur")
                .latitude(16.3067)
                .longitude(80.4365)
                .updatedAt(Instant.now())
                .build();
    }

    private RestaurantCmsConfig readConfig() {
        return cmsConfigRepository.findAll().stream()
                .findFirst()
                .orElseGet(this::buildDefaultConfig);
    }

    private RestaurantCmsConfig getOrCreateConfigForWrite() {
        return cmsConfigRepository.findAll().stream()
                .findFirst()
                .orElseGet(() -> cmsConfigRepository.save(buildDefaultConfig()));
    }

    @Override
    @Transactional(readOnly = true)
    public AboutInfoResponse getAboutInfo() {
        RestaurantCmsConfig cfg = readConfig();
        return AboutInfoResponse.builder()
                .restaurantName(cfg.getRestaurantName())
                .aboutTitle(cfg.getAboutTitle())
                .aboutStory(cfg.getAboutStory())
                .missionStatement(cfg.getMissionStatement())
                .aboutImageUrl(cfg.getAboutImageUrl())
                .establishedYear(cfg.getEstablishedYear())
                .updatedAt(cfg.getUpdatedAt())
                .build();
    }

    @Override
    public AboutInfoResponse updateAboutInfo(AboutInfoUpdateRequest request) {
        RestaurantCmsConfig cfg = getOrCreateConfigForWrite();
        if (request != null) {
            if (request.getAboutTitle() != null) cfg.setAboutTitle(request.getAboutTitle());
            if (request.getAboutStory() != null) cfg.setAboutStory(request.getAboutStory());
            if (request.getMissionStatement() != null) cfg.setMissionStatement(request.getMissionStatement());
            if (request.getAboutImageUrl() != null) cfg.setAboutImageUrl(request.getAboutImageUrl());
            if (request.getEstablishedYear() != null) cfg.setEstablishedYear(request.getEstablishedYear());
        }
        RestaurantCmsConfig saved = cmsConfigRepository.save(cfg);
        return AboutInfoResponse.builder()
                .restaurantName(saved.getRestaurantName())
                .aboutTitle(saved.getAboutTitle())
                .aboutStory(saved.getAboutStory())
                .missionStatement(saved.getMissionStatement())
                .aboutImageUrl(saved.getAboutImageUrl())
                .establishedYear(saved.getEstablishedYear())
                .updatedAt(saved.getUpdatedAt())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BannerResponse> getActiveBanners(LocalDate date) {
        LocalDate effectiveDate = date != null ? date : LocalDate.now(IST_ZONE);
        return bannerRepository.findByActiveTrueOrderByDisplayOrderAscIdAsc().stream()
                .filter(b -> (b.getStartDate() == null || !effectiveDate.isBefore(b.getStartDate()))
                        && (b.getEndDate() == null || !effectiveDate.isAfter(b.getEndDate())))
                .map(this::toBannerResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BannerResponse> getAllBanners() {
        return bannerRepository.findAllByOrderByDisplayOrderAscIdAsc().stream()
                .map(this::toBannerResponse)
                .toList();
    }

    @Override
    public BannerResponse createBanner(BannerRequest request) {
        HomepageBanner entity = HomepageBanner.builder()
                .title(request.getTitle().trim())
                .subtitle(request.getSubtitle())
                .imageUrl(request.getImageUrl().trim())
                .ctaText(request.getCtaText())
                .ctaUrl(request.getCtaUrl())
                .displayOrder(request.getDisplayOrder() != null ? request.getDisplayOrder() : 0)
                .active(request.getActive() != null ? request.getActive() : Boolean.TRUE)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .build();
        return toBannerResponse(bannerRepository.save(entity));
    }

    @Override
    public BannerResponse updateBanner(Long id, BannerRequest request) {
        HomepageBanner entity = bannerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banner not found with id: " + id));
        entity.setTitle(request.getTitle().trim());
        entity.setSubtitle(request.getSubtitle());
        entity.setImageUrl(request.getImageUrl().trim());
        entity.setCtaText(request.getCtaText());
        entity.setCtaUrl(request.getCtaUrl());
        if (request.getDisplayOrder() != null) entity.setDisplayOrder(request.getDisplayOrder());
        if (request.getActive() != null) entity.setActive(request.getActive());
        entity.setStartDate(request.getStartDate());
        entity.setEndDate(request.getEndDate());
        return toBannerResponse(bannerRepository.save(entity));
    }

    @Override
    public void deleteBanner(Long id) {
        if (!bannerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Banner not found with id: " + id);
        }
        bannerRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GalleryItemResponse> getGalleryItems(GalleryCategory category, boolean includeInactive) {
        List<GalleryItem> items = includeInactive
                ? galleryItemRepository.findAllByOrderByDisplayOrderAscIdAsc()
                : (category != null
                        ? galleryItemRepository.findByActiveTrueAndCategoryOrderByDisplayOrderAscIdAsc(category)
                        : galleryItemRepository.findByActiveTrueOrderByDisplayOrderAscIdAsc());

        return items.stream()
                .filter(item -> !includeInactive || category == null || item.getCategory() == category)
                .map(this::toGalleryResponse)
                .toList();
    }

    @Override
    public GalleryItemResponse createGalleryItem(GalleryItemRequest request) {
        GalleryItem entity = GalleryItem.builder()
                .title(request.getTitle().trim())
                .caption(request.getCaption())
                .imageUrl(request.getImageUrl().trim())
                .category(request.getCategory() != null ? request.getCategory() : GalleryCategory.FOOD)
                .displayOrder(request.getDisplayOrder() != null ? request.getDisplayOrder() : 0)
                .active(request.getActive() != null ? request.getActive() : Boolean.TRUE)
                .build();
        return toGalleryResponse(galleryItemRepository.save(entity));
    }

    @Override
    public GalleryItemResponse updateGalleryItem(Long id, GalleryItemRequest request) {
        GalleryItem entity = galleryItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Gallery item not found with id: " + id));
        entity.setTitle(request.getTitle().trim());
        entity.setCaption(request.getCaption());
        entity.setImageUrl(request.getImageUrl().trim());
        if (request.getCategory() != null) entity.setCategory(request.getCategory());
        if (request.getDisplayOrder() != null) entity.setDisplayOrder(request.getDisplayOrder());
        if (request.getActive() != null) entity.setActive(request.getActive());
        return toGalleryResponse(galleryItemRepository.save(entity));
    }

    @Override
    public void deleteGalleryItem(Long id) {
        if (!galleryItemRepository.existsById(id)) {
            throw new ResourceNotFoundException("Gallery item not found with id: " + id);
        }
        galleryItemRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChefProfileResponse> getChefProfiles(boolean includeInactive) {
        List<ChefProfile> profiles = includeInactive
                ? chefProfileRepository.findAllByOrderByDisplayOrderAscIdAsc()
                : chefProfileRepository.findByActiveTrueOrderByDisplayOrderAscIdAsc();
        return profiles.stream().map(this::toChefResponse).toList();
    }

    @Override
    public ChefProfileResponse createChefProfile(ChefProfileRequest request) {
        ChefProfile entity = ChefProfile.builder()
                .name(request.getName().trim())
                .roleTitle(request.getRoleTitle().trim())
                .specialty(request.getSpecialty())
                .bio(request.getBio())
                .yearsOfExperience(request.getYearsOfExperience())
                .photoUrl(request.getPhotoUrl())
                .displayOrder(request.getDisplayOrder() != null ? request.getDisplayOrder() : 0)
                .active(request.getActive() != null ? request.getActive() : Boolean.TRUE)
                .build();
        return toChefResponse(chefProfileRepository.save(entity));
    }

    @Override
    public ChefProfileResponse updateChefProfile(Long id, ChefProfileRequest request) {
        ChefProfile entity = chefProfileRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Chef profile not found with id: " + id));
        entity.setName(request.getName().trim());
        entity.setRoleTitle(request.getRoleTitle().trim());
        entity.setSpecialty(request.getSpecialty());
        entity.setBio(request.getBio());
        entity.setYearsOfExperience(request.getYearsOfExperience());
        entity.setPhotoUrl(request.getPhotoUrl());
        if (request.getDisplayOrder() != null) entity.setDisplayOrder(request.getDisplayOrder());
        if (request.getActive() != null) entity.setActive(request.getActive());
        return toChefResponse(chefProfileRepository.save(entity));
    }

    @Override
    public void deleteChefProfile(Long id) {
        if (!chefProfileRepository.existsById(id)) {
            throw new ResourceNotFoundException("Chef profile not found with id: " + id);
        }
        chefProfileRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public ContactInfoResponse getContactInfo() {
        RestaurantCmsConfig cfg = readConfig();
        return ContactInfoResponse.builder()
                .restaurantName(cfg.getRestaurantName())
                .primaryPhone(cfg.getPrimaryPhone())
                .secondaryPhone(cfg.getSecondaryPhone())
                .contactEmail(cfg.getContactEmail())
                .supportEmail(cfg.getSupportEmail())
                .addressLine1(cfg.getAddressLine1())
                .addressLine2(cfg.getAddressLine2())
                .city(cfg.getCity())
                .state(cfg.getState())
                .pincode(cfg.getPincode())
                .googleMapsUrl(cfg.getGoogleMapsUrl())
                .latitude(cfg.getLatitude())
                .longitude(cfg.getLongitude())
                .updatedAt(cfg.getUpdatedAt())
                .build();
    }

    @Override
    public ContactInfoResponse updateContactInfo(ContactInfoUpdateRequest request) {
        RestaurantCmsConfig cfg = getOrCreateConfigForWrite();
        if (request != null) {
            if (request.getPrimaryPhone() != null) cfg.setPrimaryPhone(request.getPrimaryPhone());
            if (request.getSecondaryPhone() != null) cfg.setSecondaryPhone(request.getSecondaryPhone());
            if (request.getContactEmail() != null) cfg.setContactEmail(request.getContactEmail());
            if (request.getSupportEmail() != null) cfg.setSupportEmail(request.getSupportEmail());
            if (request.getAddressLine1() != null) cfg.setAddressLine1(request.getAddressLine1());
            if (request.getAddressLine2() != null) cfg.setAddressLine2(request.getAddressLine2());
            if (request.getCity() != null) cfg.setCity(request.getCity());
            if (request.getState() != null) cfg.setState(request.getState());
            if (request.getPincode() != null) cfg.setPincode(request.getPincode());
            if (request.getGoogleMapsUrl() != null) cfg.setGoogleMapsUrl(request.getGoogleMapsUrl());
            if (request.getLatitude() != null) cfg.setLatitude(request.getLatitude());
            if (request.getLongitude() != null) cfg.setLongitude(request.getLongitude());
        }
        RestaurantCmsConfig saved = cmsConfigRepository.save(cfg);
        return ContactInfoResponse.builder()
                .restaurantName(saved.getRestaurantName())
                .primaryPhone(saved.getPrimaryPhone())
                .secondaryPhone(saved.getSecondaryPhone())
                .contactEmail(saved.getContactEmail())
                .supportEmail(saved.getSupportEmail())
                .addressLine1(saved.getAddressLine1())
                .addressLine2(saved.getAddressLine2())
                .city(saved.getCity())
                .state(saved.getState())
                .pincode(saved.getPincode())
                .googleMapsUrl(saved.getGoogleMapsUrl())
                .latitude(saved.getLatitude())
                .longitude(saved.getLongitude())
                .updatedAt(saved.getUpdatedAt())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SocialMediaResponse> getSocialMediaLinks(boolean includeInactive) {
        List<SocialMediaLink> links = includeInactive
                ? socialMediaLinkRepository.findAllByOrderByDisplayOrderAscIdAsc()
                : socialMediaLinkRepository.findByActiveTrueOrderByDisplayOrderAscIdAsc();
        return links.stream().map(this::toSocialResponse).toList();
    }

    @Override
    public SocialMediaResponse createSocialMediaLink(SocialMediaRequest request) {
        SocialMediaLink entity = SocialMediaLink.builder()
                .platform(request.getPlatform())
                .handle(request.getHandle())
                .profileUrl(request.getProfileUrl().trim())
                .displayOrder(request.getDisplayOrder() != null ? request.getDisplayOrder() : 0)
                .active(request.getActive() != null ? request.getActive() : Boolean.TRUE)
                .build();
        return toSocialResponse(socialMediaLinkRepository.save(entity));
    }

    @Override
    public SocialMediaResponse updateSocialMediaLink(Long id, SocialMediaRequest request) {
        SocialMediaLink entity = socialMediaLinkRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Social media link not found with id: " + id));
        entity.setPlatform(request.getPlatform());
        entity.setHandle(request.getHandle());
        entity.setProfileUrl(request.getProfileUrl().trim());
        if (request.getDisplayOrder() != null) entity.setDisplayOrder(request.getDisplayOrder());
        if (request.getActive() != null) entity.setActive(request.getActive());
        return toSocialResponse(socialMediaLinkRepository.save(entity));
    }

    @Override
    public void deleteSocialMediaLink(Long id) {
        if (!socialMediaLinkRepository.existsById(id)) {
            throw new ResourceNotFoundException("Social media link not found with id: " + id);
        }
        socialMediaLinkRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FaqResponse> getFaqs(String category, boolean includeInactive) {
        List<FaqItem> faqs;
        if (includeInactive) {
            faqs = faqItemRepository.findAllByOrderByDisplayOrderAscIdAsc();
        } else if (category != null && !category.isBlank()) {
            faqs = faqItemRepository.findByActiveTrueAndCategoryIgnoreCaseOrderByDisplayOrderAscIdAsc(category.trim());
        } else {
            faqs = faqItemRepository.findByActiveTrueOrderByDisplayOrderAscIdAsc();
        }

        return faqs.stream()
                .filter(f -> !includeInactive || category == null || category.isBlank()
                        || (f.getCategory() != null && f.getCategory().equalsIgnoreCase(category.trim())))
                .map(this::toFaqResponse)
                .toList();
    }

    @Override
    public FaqResponse createFaq(FaqRequest request) {
        FaqItem entity = FaqItem.builder()
                .question(request.getQuestion().trim())
                .answer(request.getAnswer().trim())
                .category(request.getCategory() != null && !request.getCategory().isBlank()
                        ? request.getCategory().trim().toUpperCase(Locale.ROOT)
                        : "GENERAL")
                .displayOrder(request.getDisplayOrder() != null ? request.getDisplayOrder() : 0)
                .active(request.getActive() != null ? request.getActive() : Boolean.TRUE)
                .build();
        return toFaqResponse(faqItemRepository.save(entity));
    }

    @Override
    public FaqResponse updateFaq(Long id, FaqRequest request) {
        FaqItem entity = faqItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("FAQ item not found with id: " + id));
        entity.setQuestion(request.getQuestion().trim());
        entity.setAnswer(request.getAnswer().trim());
        if (request.getCategory() != null && !request.getCategory().isBlank()) {
            entity.setCategory(request.getCategory().trim().toUpperCase(Locale.ROOT));
        }
        if (request.getDisplayOrder() != null) entity.setDisplayOrder(request.getDisplayOrder());
        if (request.getActive() != null) entity.setActive(request.getActive());
        return toFaqResponse(faqItemRepository.save(entity));
    }

    @Override
    public void deleteFaq(Long id) {
        if (!faqItemRepository.existsById(id)) {
            throw new ResourceNotFoundException("FAQ item not found with id: " + id);
        }
        faqItemRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public LegalDocumentResponse getPrivacyPolicy() {
        LegalDocument doc = legalDocumentRepository.findByPolicyType(PolicyType.PRIVACY_POLICY)
                .orElseGet(() -> LegalDocument.builder()
                        .policyType(PolicyType.PRIVACY_POLICY)
                        .title("Privacy Policy")
                        .version("1.0")
                        .effectiveDate(LocalDate.of(2026, 1, 1))
                        .content("Godavari's Kitchen collects only necessary contact, reservation, order, and delivery details to fulfill your requests.")
                        .active(Boolean.TRUE)
                        .updatedAt(Instant.now())
                        .build());
        return toLegalResponse(doc);
    }

    @Override
    public LegalDocumentResponse upsertPrivacyPolicy(LegalDocumentRequest request) {
        LegalDocument doc = legalDocumentRepository.findByPolicyType(PolicyType.PRIVACY_POLICY)
                .orElseGet(() -> LegalDocument.builder().policyType(PolicyType.PRIVACY_POLICY).build());
        doc.setTitle(request.getTitle().trim());
        doc.setVersion(request.getVersion() != null ? request.getVersion() : "1.0");
        doc.setEffectiveDate(request.getEffectiveDate() != null ? request.getEffectiveDate() : LocalDate.now(IST_ZONE));
        doc.setContent(request.getContent());
        doc.setActive(request.getActive() != null ? request.getActive() : Boolean.TRUE);
        return toLegalResponse(legalDocumentRepository.save(doc));
    }

    @Override
    @Transactional(readOnly = true)
    public LegalDocumentResponse getTermsAndConditions() {
        LegalDocument doc = legalDocumentRepository.findByPolicyType(PolicyType.TERMS_AND_CONDITIONS)
                .orElseGet(() -> LegalDocument.builder()
                        .policyType(PolicyType.TERMS_AND_CONDITIONS)
                        .title("Terms and Conditions")
                        .version("1.0")
                        .effectiveDate(LocalDate.of(2026, 1, 1))
                        .content("By placing an order or booking a table with Godavari's Kitchen, you agree to our dining, delivery, and cancellation policies.")
                        .active(Boolean.TRUE)
                        .updatedAt(Instant.now())
                        .build());
        return toLegalResponse(doc);
    }

    @Override
    public LegalDocumentResponse upsertTermsAndConditions(LegalDocumentRequest request) {
        LegalDocument doc = legalDocumentRepository.findByPolicyType(PolicyType.TERMS_AND_CONDITIONS)
                .orElseGet(() -> LegalDocument.builder().policyType(PolicyType.TERMS_AND_CONDITIONS).build());
        doc.setTitle(request.getTitle().trim());
        doc.setVersion(request.getVersion() != null ? request.getVersion() : "1.0");
        doc.setEffectiveDate(request.getEffectiveDate() != null ? request.getEffectiveDate() : LocalDate.now(IST_ZONE));
        doc.setContent(request.getContent());
        doc.setActive(request.getActive() != null ? request.getActive() : Boolean.TRUE);
        return toLegalResponse(legalDocumentRepository.save(doc));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OpeningHoursResponse> getOpeningHours() {
        List<OpeningHoursSlot> existing = openingHoursRepository.findAllByOrderByIdAsc();
        if (!existing.isEmpty()) {
            return existing.stream().map(this::toOpeningHours12h).toList();
        }
        Instant now = Instant.now();
        return List.of(DayOfWeek.values()).stream()
                .map(day -> {
                    OpeningHoursResponse resp = new OpeningHoursResponse();
                    resp.setDayOfWeek(day);
                    resp.setOpenTime(LocalTime.of(11, 30));
                    resp.setCloseTime(LocalTime.of(23, 0));
                    resp.setClosed(Boolean.FALSE);
                    resp.setActive(Boolean.TRUE);
                    resp.setNote("Lunch & Dinner Service");
                    resp.setUpdatedAt(now);
                    return resp;
                })
                .toList();
    }

    @Override
    public List<OpeningHoursResponse> upsertOpeningHours(List<OpeningHoursRequest> slots) {
        if (slots != null) {
            for (OpeningHoursRequest req : slots) {
                DayOfWeek parsedDay = DayOfWeek.valueOf(req.getDayOfWeek().trim().toUpperCase(Locale.ROOT));
                OpeningHoursSlot entity = openingHoursRepository.findByDayOfWeek(parsedDay)
                        .orElseGet(OpeningHoursSlot::new);
                entity.setDayOfWeek(parsedDay);
                boolean isClosed = Boolean.TRUE.equals(req.getClosed());
                entity.setClosed(isClosed);
                entity.setOpenTime(isClosed ? null : parse12HourTime(req.getOpeningTime()));
                entity.setCloseTime(isClosed ? null : parse12HourTime(req.getClosingTime()));
                entity.setActive(req.getActive() != null ? req.getActive() : Boolean.TRUE);
                entity.setNote(req.getNote());
                openingHoursRepository.save(entity);
            }
        }
        return openingHoursRepository.findAllByOrderByIdAsc().stream()
                .map(this::toOpeningHours12h)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HolidayResponse> getHolidays(LocalDate fromDate, boolean includeInactive) {
        LocalDate effectiveFrom = fromDate != null ? fromDate : LocalDate.now(IST_ZONE);
        List<HolidayEntry> list = includeInactive
                ? holidayEntryRepository.findAllByOrderByHolidayDateAscIdAsc()
                : holidayEntryRepository.findByActiveTrueAndHolidayDateGreaterThanEqualOrderByHolidayDateAsc(effectiveFrom);

        return list.stream()
                .filter(h -> !includeInactive || !h.getHolidayDate().isBefore(effectiveFrom))
                .map(this::toHolidayResponse)
                .toList();
    }

    @Override
    public HolidayResponse createHoliday(HolidayRequest request) {
        HolidayType type = request.getHolidayType() != null ? request.getHolidayType() : HolidayType.CLOSED;
        boolean isClosed = type == HolidayType.CLOSED;
        HolidayEntry entity = HolidayEntry.builder()
                .holidayDate(request.getHolidayDate())
                .title(request.getTitle().trim())
                .holidayType(type)
                .specialOpenTime(isClosed ? null : parse12HourTime(request.getSpecialOpenTime()))
                .specialCloseTime(isClosed ? null : parse12HourTime(request.getSpecialCloseTime()))
                .description(request.getDescription())
                .active(request.getActive() != null ? request.getActive() : Boolean.TRUE)
                .build();
        return toHolidayResponse(holidayEntryRepository.save(entity));
    }

    @Override
    public HolidayResponse updateHoliday(Long id, HolidayRequest request) {
        HolidayEntry entity = holidayEntryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Holiday entry not found with id: " + id));
        entity.setHolidayDate(request.getHolidayDate());
        entity.setTitle(request.getTitle().trim());
        HolidayType effectiveType = request.getHolidayType() != null ? request.getHolidayType() : entity.getHolidayType();
        entity.setHolidayType(effectiveType);
        boolean isClosed = effectiveType == HolidayType.CLOSED;
        entity.setSpecialOpenTime(isClosed ? null : parse12HourTime(request.getSpecialOpenTime()));
        entity.setSpecialCloseTime(isClosed ? null : parse12HourTime(request.getSpecialCloseTime()));
        entity.setDescription(request.getDescription());
        if (request.getActive() != null) entity.setActive(request.getActive());
        return toHolidayResponse(holidayEntryRepository.save(entity));
    }

    @Override
    public void deleteHoliday(Long id) {
        if (!holidayEntryRepository.existsById(id)) {
            throw new ResourceNotFoundException("Holiday entry not found with id: " + id);
        }
        holidayEntryRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public RestaurantInfoResponse getRestaurantInfo() {
        RestaurantCmsConfig cfg = readConfig();
        return RestaurantInfoResponse.builder()
                .restaurantName(cfg.getRestaurantName())
                .tagline(cfg.getTagline())
                .cuisineType(cfg.getCuisineType())
                .fssaiNumber(cfg.getFssaiNumber())
                .gstNumber(cfg.getGstNumber())
                .currencyCode(cfg.getCurrencyCode())
                .updatedAt(cfg.getUpdatedAt())
                .build();
    }

    @Override
    public RestaurantInfoResponse updateRestaurantInfo(RestaurantInfoUpdateRequest request) {
        RestaurantCmsConfig cfg = getOrCreateConfigForWrite();
        if (request != null) {
            if (request.getRestaurantName() != null && !request.getRestaurantName().isBlank()) {
                cfg.setRestaurantName(request.getRestaurantName().trim());
            }
            if (request.getTagline() != null) cfg.setTagline(request.getTagline());
            if (request.getCuisineType() != null) cfg.setCuisineType(request.getCuisineType());
            if (request.getFssaiNumber() != null) cfg.setFssaiNumber(request.getFssaiNumber());
            if (request.getGstNumber() != null) cfg.setGstNumber(request.getGstNumber());
            if (request.getCurrencyCode() != null) cfg.setCurrencyCode(request.getCurrencyCode());
        }
        RestaurantCmsConfig saved = cmsConfigRepository.save(cfg);
        return RestaurantInfoResponse.builder()
                .restaurantName(saved.getRestaurantName())
                .tagline(saved.getTagline())
                .cuisineType(saved.getCuisineType())
                .fssaiNumber(saved.getFssaiNumber())
                .gstNumber(saved.getGstNumber())
                .currencyCode(saved.getCurrencyCode())
                .updatedAt(saved.getUpdatedAt())
                .build();
    }

    private BannerResponse toBannerResponse(HomepageBanner b) {
        return BannerResponse.builder()
                .id(b.getId())
                .title(b.getTitle())
                .subtitle(b.getSubtitle())
                .imageUrl(b.getImageUrl())
                .ctaText(b.getCtaText())
                .ctaUrl(b.getCtaUrl())
                .displayOrder(b.getDisplayOrder())
                .active(b.getActive())
                .startDate(b.getStartDate())
                .endDate(b.getEndDate())
                .createdAt(b.getCreatedAt())
                .updatedAt(b.getUpdatedAt())
                .build();
    }

    private GalleryItemResponse toGalleryResponse(GalleryItem g) {
        return GalleryItemResponse.builder()
                .id(g.getId())
                .title(g.getTitle())
                .caption(g.getCaption())
                .imageUrl(g.getImageUrl())
                .category(g.getCategory())
                .displayOrder(g.getDisplayOrder())
                .active(g.getActive())
                .createdAt(g.getCreatedAt())
                .updatedAt(g.getUpdatedAt())
                .build();
    }

    private ChefProfileResponse toChefResponse(ChefProfile c) {
        return ChefProfileResponse.builder()
                .id(c.getId())
                .name(c.getName())
                .roleTitle(c.getRoleTitle())
                .specialty(c.getSpecialty())
                .bio(c.getBio())
                .yearsOfExperience(c.getYearsOfExperience())
                .photoUrl(c.getPhotoUrl())
                .displayOrder(c.getDisplayOrder())
                .active(c.getActive())
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .build();
    }

    private SocialMediaResponse toSocialResponse(SocialMediaLink s) {
        return SocialMediaResponse.builder()
                .id(s.getId())
                .platform(s.getPlatform())
                .handle(s.getHandle())
                .profileUrl(s.getProfileUrl())
                .displayOrder(s.getDisplayOrder())
                .active(s.getActive())
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .build();
    }

    private FaqResponse toFaqResponse(FaqItem f) {
        return FaqResponse.builder()
                .id(f.getId())
                .question(f.getQuestion())
                .answer(f.getAnswer())
                .category(f.getCategory())
                .displayOrder(f.getDisplayOrder())
                .active(f.getActive())
                .createdAt(f.getCreatedAt())
                .updatedAt(f.getUpdatedAt())
                .build();
    }

    private LegalDocumentResponse toLegalResponse(LegalDocument doc) {
        return LegalDocumentResponse.builder()
                .id(doc.getId())
                .policyType(doc.getPolicyType())
                .title(doc.getTitle())
                .version(doc.getVersion())
                .effectiveDate(doc.getEffectiveDate())
                .content(doc.getContent())
                .active(doc.getActive())
                .updatedAt(doc.getUpdatedAt())
                .build();
    }

    private HolidayResponse toHolidayResponse(HolidayEntry h) {
        return HolidayResponse.builder()
                .id(h.getId())
                .holidayDate(h.getHolidayDate())
                .title(h.getTitle())
                .holidayType(h.getHolidayType())
                .specialOpenTime(h.getSpecialOpenTime())
                .specialCloseTime(h.getSpecialCloseTime())
                .description(h.getDescription())
                .active(h.getActive())
                .createdAt(h.getCreatedAt())
                .updatedAt(h.getUpdatedAt())
                .build();
    }
}