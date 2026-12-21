
package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.MenuReviewRequest;
import com.godavariskitchen.dto.response.MenuResponse;
import com.godavariskitchen.dto.response.MenuReviewResponse;
import com.godavariskitchen.entity.Menu;
import com.godavariskitchen.entity.MenuReview;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.enums.Role;
import com.godavariskitchen.repository.MenuRepository;
import com.godavariskitchen.repository.MenuReviewRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.MenuSortingService;

@Service
@Transactional(readOnly = true)
public class MenuSortingServiceImpl implements MenuSortingService {

    private final MenuRepository menuRepository;
    private final MenuReviewRepository menuReviewRepository;
    private final UserRepository userRepository;

    public MenuSortingServiceImpl(
            MenuRepository menuRepository,
            MenuReviewRepository menuReviewRepository,
            UserRepository userRepository) {

        this.menuRepository = menuRepository;
        this.menuReviewRepository = menuReviewRepository;
        this.userRepository = userRepository;
    }

    // ==========================================
    // FEATURE #68: PRICE LOW TO HIGH
    // ==========================================

    @Override
    public List<MenuResponse> getMenuItemsByPriceLowToHigh() {

        LocalDateTime now = LocalDateTime.now();

        return menuRepository.findByActiveTrueOrderByPriceAsc()
                .stream()
                .filter(menu -> isVisibleBySchedule(menu, now))
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // FEATURE #68: PRICE HIGH TO LOW
    // ==========================================

    @Override
    public List<MenuResponse> getMenuItemsByPriceHighToLow() {

        LocalDateTime now = LocalDateTime.now();

        return menuRepository.findByActiveTrueOrderByPriceDesc()
                .stream()
                .filter(menu -> isVisibleBySchedule(menu, now))
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // FEATURE #69: RATING HIGH TO LOW
    // ==========================================

    @Override
    public List<MenuResponse> getMenuItemsByRatingHighToLow() {

        Map<Long, Double> ratings = getAverageRatingMap();

        LocalDateTime now = LocalDateTime.now();

        return menuRepository.findByActiveTrue()
                .stream()
                .filter(menu -> isVisibleBySchedule(menu, now))
                .sorted(
                    Comparator.comparing(
                        (Menu menu) -> ratings.get(menu.getId()),
                        Comparator.nullsLast(Comparator.reverseOrder())
                    )
                )
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // FEATURE #69: RATING LOW TO HIGH
    // ==========================================

    @Override
    public List<MenuResponse> getMenuItemsByRatingLowToHigh() {

        Map<Long, Double> ratings = getAverageRatingMap();

        LocalDateTime now = LocalDateTime.now();

        return menuRepository.findByActiveTrue()
                .stream()
                .filter(menu -> isVisibleBySchedule(menu, now))
                .sorted(
                    Comparator.comparing(
                        (Menu menu) -> ratings.get(menu.getId()),
                        Comparator.nullsLast(Comparator.naturalOrder())
                    )
                )
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // FEATURE #69: CALCULATE AVERAGE RATINGS
    // ==========================================

    private Map<Long, Double> getAverageRatingMap() {

        Map<Long, Double> ratings = new HashMap<>();

        List<Object[]> results =
                menuReviewRepository.findAverageRatingsForAllMenuItems();

        for (Object[] result : results) {

            Long menuId = ((Number) result[0]).longValue();

            Double averageRating =
                    ((Number) result[1]).doubleValue();

            ratings.put(menuId, averageRating);
        }

        return ratings;
    }

    // ==========================================
    // FEATURE #69: SUBMIT OR UPDATE REVIEW
    // ==========================================

    @Override
    @Transactional
    public MenuReviewResponse submitOrUpdateReview(
            Long menuId,
            String customerEmail,
            MenuReviewRequest request) {

        if (request == null || request.getRating() == null
                || request.getRating() < 1
                || request.getRating() > 5) {

            throw new IllegalArgumentException(
                    "Rating must be between 1 and 5"
            );
        }

        if (request.getReview() != null
                && request.getReview().length() > 1000) {

            throw new IllegalArgumentException(
                    "Review cannot exceed 1000 characters"
            );
        }

        User customer = userRepository.findByEmail(customerEmail)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Customer not found"
                ));

        if (customer.getRole() != Role.CUSTOMER) {

            throw new IllegalArgumentException(
                    "Only customers can submit reviews"
            );
        }

        Menu menu = menuRepository.findById(menuId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Menu item not found"
                ));

        if (!Boolean.TRUE.equals(menu.getActive())) {

            throw new IllegalArgumentException(
                    "Reviews cannot be submitted for inactive menu items"
            );
        }

        Optional<MenuReview> existingReview =
                menuReviewRepository.findByMenuIdAndCustomerId(
                        menuId,
                        customer.getId()
                );

        MenuReview menuReview = existingReview.orElseGet(
                () -> MenuReview.builder()
                        .menu(menu)
                        .customer(customer)
                        .build()
        );

        menuReview.setRating(request.getRating());
        menuReview.setReview(request.getReview());

        MenuReview savedReview =
                menuReviewRepository.save(menuReview);

        return mapToReviewResponse(savedReview);
    }

    // ==========================================
    // FEATURE #69: GET MENU ITEM REVIEWS
    // ==========================================

    @Override
    public List<MenuReviewResponse> getReviewsByMenuId(Long menuId) {

        if (!menuRepository.existsById(menuId)) {

            throw new IllegalArgumentException(
                    "Menu item not found"
            );
        }

        return menuReviewRepository
                .findByMenuIdOrderByCreatedAtDesc(menuId)
                .stream()
                .map(this::mapToReviewResponse)
                .toList();
    }

    // ==========================================
    // FEATURE #69: MAP REVIEW ENTITY TO RESPONSE
    // ==========================================

    private MenuReviewResponse mapToReviewResponse(
            MenuReview review) {

        User customer = review.getCustomer();

        String customerName =
                customer.getFirstName() + " " + customer.getLastName();

        return MenuReviewResponse.builder()
                .id(review.getId())
                .menuId(review.getMenu().getId())
                .customerId(customer.getId())
                .customerName(customerName)
                .rating(review.getRating())
                .review(review.getReview())
                .createdAt(review.getCreatedAt())
                .updatedAt(review.getUpdatedAt())
                .build();
    }

    // ==========================================
    // FEATURE #67: SCHEDULE VISIBILITY
    // ==========================================

    private boolean isVisibleBySchedule(
            Menu menu,
            LocalDateTime now) {

        if (!Boolean.TRUE.equals(menu.getScheduled())) {
            return true;
        }

        LocalDateTime start = menu.getScheduleStartDateTime();
        LocalDateTime end = menu.getScheduleEndDateTime();

        if (start == null || end == null) {
            return false;
        }

        return !now.isBefore(start) && !now.isAfter(end);
    }
}
