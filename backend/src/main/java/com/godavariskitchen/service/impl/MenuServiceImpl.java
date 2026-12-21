
package com.godavariskitchen.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.MenuRequest;
import com.godavariskitchen.dto.response.MenuResponse;
import com.godavariskitchen.entity.Menu;
import com.godavariskitchen.entity.OrderOnline;
import com.godavariskitchen.entity.OrderOnlineStatus;
import com.godavariskitchen.enums.MenuCategory;
import com.godavariskitchen.enums.SpiceLevel;
import com.godavariskitchen.repository.MenuRepository;
import com.godavariskitchen.repository.OrderOnlineRepository;
import com.godavariskitchen.service.MenuService;
import com.godavariskitchen.util.MenuAvailability;

@Service
public class MenuServiceImpl implements MenuService {

    private final MenuRepository menuRepository;
    private final OrderOnlineRepository orderOnlineRepository;

    public MenuServiceImpl(
            MenuRepository menuRepository,
            OrderOnlineRepository orderOnlineRepository) {

        this.menuRepository = menuRepository;
        this.orderOnlineRepository = orderOnlineRepository;
    }

    // ==========================================
    // CREATE MENU ITEM
    // ==========================================

    @Override
    @Transactional
    public MenuResponse createMenuItem(MenuRequest request) {

        Menu menu = new Menu();

        menu.setName(request.getName().trim());
        menu.setDescription(request.getDescription());
        menu.setPrice(request.getPrice());
        menu.setImageUrl(request.getImageUrl());
        menu.setCategory(request.getCategory());

        // FEATURE #58: Spice level
        menu.setSpiceLevel(
                request.getSpiceLevel() != null
                        ? request.getSpiceLevel()
                        : SpiceLevel.MEDIUM
        );

        // FEATURE #59: Food details
        menu.setIngredients(request.getIngredients());
        menu.setAllergens(request.getAllergens());
        menu.setServingSize(request.getServingSize());
        menu.setCalories(request.getCalories());

        // FEATURE #60: Availability
        menu.setAvailable(
                request.getAvailable() != null
                        ? request.getAvailable()
                        : true
        );

        // FEATURE #61: Out-of-stock status
        menu.setOutOfStock(
                request.getOutOfStock() != null
                        ? request.getOutOfStock()
                        : false
        );

        // FEATURE #62: Preparation time
        menu.setPreparationTime(request.getPreparationTime());

        menu.setVegetarian(
                request.getVegetarian() != null
                        ? request.getVegetarian()
                        : true
        );

        // FEATURE #43: Signature status
        menu.setSignature(
                request.getSignature() != null
                        ? request.getSignature()
                        : false
        );

        // FEATURE #65: Featured status
        menu.setFeatured(
                request.getFeatured() != null
                        ? request.getFeatured()
                        : false
        );

        menu.setFeaturedPriority(
                request.getFeaturedPriority() != null
                        ? request.getFeaturedPriority()
                        : 0
        );

        // FEATURE #66: Seasonal status
        boolean seasonal =
                Boolean.TRUE.equals(request.getSeasonal());

        validateSeasonalDates(
                seasonal,
                request.getSeasonStartDate(),
                request.getSeasonEndDate()
        );

        menu.setSeasonal(seasonal);

        menu.setSeasonStartDate(
                seasonal ? request.getSeasonStartDate() : null
        );

        menu.setSeasonEndDate(
                seasonal ? request.getSeasonEndDate() : null
        );

        // FEATURE #67: Menu scheduling
        boolean scheduled =
                Boolean.TRUE.equals(request.getScheduled());

        validateScheduleDates(
                scheduled,
                request.getScheduleStartDateTime(),
                request.getScheduleEndDateTime()
        );

        menu.setScheduled(scheduled);

        menu.setScheduleStartDateTime(
                scheduled ? request.getScheduleStartDateTime() : null
        );

        menu.setScheduleEndDateTime(
                scheduled ? request.getScheduleEndDateTime() : null
        );

        menu.setActive(true);

        LocalDateTime now = LocalDateTime.now();

        menu.setCreatedAt(now);
        menu.setUpdatedAt(now);

        Menu savedMenu = menuRepository.save(menu);

        return MenuResponse.fromEntity(savedMenu);
    }

    // ==========================================
    // GET MENU ITEM BY ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public MenuResponse getMenuItem(Long id) {

        Menu menu = menuRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() ->
                        new RuntimeException("Menu item not found"));

        if (!isVisibleBySchedule(menu)) {
            throw new RuntimeException("Menu item not found");
        }

        return MenuResponse.fromEntity(menu);
    }

    // ==========================================
    // GET ALL ACTIVE MENU ITEMS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> getAllMenuItems() {

        return menuRepository.findByActiveTrue()
                .stream()
                .filter(this::isVisibleBySchedule)
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // FEATURE #40: EXPLORE OUR MENU
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> getExploreMenu() {

        return menuRepository
                .findByActiveTrueAndAvailableTrueOrderByNameAsc()
                .stream()
                .filter(this::isVisibleBySchedule)
                .filter(this::isOrderable)
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // FEATURE #60 + #61:
    // GET AVAILABLE MENU ITEMS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> getAvailableMenuItems() {

        return menuRepository.findByAvailableTrueAndActiveTrue()
                .stream()
                .filter(this::isVisibleBySchedule)
                .filter(this::isOrderable)
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // GET VEGETARIAN MENU ITEMS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> getVegetarianMenuItems() {

        return menuRepository.findByVegetarianTrueAndActiveTrue()
                .stream()
                .filter(this::isVisibleBySchedule)
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // FEATURE #57: NON-VEGETARIAN MENU ITEMS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> getNonVegetarianMenuItems() {

        return menuRepository
                .findByVegetarianFalseAndActiveTrue()
                .stream()
                .filter(this::isVisibleBySchedule)
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // SEARCH MENU ITEMS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> searchMenuItems(String name) {

        if (name == null || name.trim().isEmpty()) {
            return getAllMenuItems();
        }

        return menuRepository
                .findByNameContainingIgnoreCaseAndActiveTrue(
                        name.trim()
                )
                .stream()
                .filter(this::isVisibleBySchedule)
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // GET MENU ITEMS BY CATEGORY
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> getMenuItemsByCategory(
            MenuCategory category) {

        return menuRepository
                .findByCategoryAndActiveTrue(category)
                .stream()
                .filter(this::isVisibleBySchedule)
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // FEATURE #60 + #61:
    // AVAILABLE MENU ITEMS BY CATEGORY
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> getAvailableMenuItemsByCategory(
            MenuCategory category) {

        return menuRepository
                .findByCategoryAndActiveTrueAndAvailableTrue(category)
                .stream()
                .filter(this::isVisibleBySchedule)
                .filter(this::isOrderable)
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // FEATURE #43: CHEF'S RECOMMENDATIONS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> getSignatureMenuItems() {

        return menuRepository
                .findBySignatureTrueAndActiveTrue()
                .stream()
                .filter(this::isVisibleBySchedule)
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // FEATURE #43 + #61:
    // AVAILABLE CHEF'S RECOMMENDATIONS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> getAvailableSignatureMenuItems() {

        return menuRepository
                .findBySignatureTrueAndActiveTrueAndAvailableTrue()
                .stream()
                .filter(this::isVisibleBySchedule)
                .filter(this::isOrderable)
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // FEATURE #63: POPULAR ITEMS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> getPopularMenuItems() {

        // Step 1: Get delivered quantities
        List<Object[]> popularResults =
                orderOnlineRepository.findPopularMenuItems(
                        OrderOnlineStatus.DELIVERED
                );

        // Step 2: Return empty list if no delivered orders
        if (popularResults.isEmpty()) {
            return List.of();
        }

        // Step 3: Extract menu IDs in popularity order
        List<Long> popularMenuIds = popularResults.stream()
                .map(row -> ((Number) row[0]).longValue())
                .toList();

        // Step 4: Retrieve active menu items
        Map<Long, Menu> menuMap = menuRepository
                .findByIdInAndActiveTrue(popularMenuIds)
                .stream()
                .collect(Collectors.toMap(
                        Menu::getId,
                        Function.identity()
                ));

        // Step 5: Preserve popularity ranking
        // and exclude unavailable dishes
        return popularMenuIds.stream()
                .map(menuMap::get)
                .filter(menu -> menu != null)
                .filter(this::isVisibleBySchedule)
                .filter(menu ->
                        Boolean.TRUE.equals(menu.getAvailable()))
                .filter(this::isOrderable)
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // FEATURE #64: RECOMMENDED ITEMS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> getRecommendedMenuItems(
            Long customerId) {

        if (customerId == null) {
            throw new IllegalArgumentException(
                    "Customer ID cannot be null"
            );
        }

        // Step 1: Get customer's delivered orders
        List<OrderOnline> deliveredOrders =
                orderOnlineRepository.findByCustomerIdAndStatus(
                        customerId,
                        OrderOnlineStatus.DELIVERED
                );

        // Step 2: Get active and orderable menu items
        List<Menu> availableMenuItems =
                menuRepository.findByAvailableTrueAndActiveTrue()
                        .stream()
                        .filter(this::isVisibleBySchedule)
                        .filter(this::isOrderable)
                        .toList();

        // Step 3: New customer fallback
        if (deliveredOrders.isEmpty()) {

            return availableMenuItems.stream()
                    .sorted(
                            Comparator.comparing(
                                    (Menu menu) ->
                                            !Boolean.TRUE.equals(
                                                    menu.getSignature()
                                            )
                            )
                            .thenComparing(
                                    Menu::getName,
                                    String.CASE_INSENSITIVE_ORDER
                            )
                    )
                    .map(MenuResponse::fromEntity)
                    .toList();
        }

        // Step 4: Collect previously ordered menu IDs
        Set<Long> orderedMenuIds = deliveredOrders.stream()
                .map(OrderOnline::getMenuItemId)
                .collect(Collectors.toSet());

        // Step 5: Retrieve active items from order history
        Map<Long, Menu> orderedMenuMap = menuRepository
                .findByIdInAndActiveTrue(
                        List.copyOf(orderedMenuIds)
                )
                .stream()
                .collect(Collectors.toMap(
                        Menu::getId,
                        Function.identity()
                ));

        // Step 6: Calculate category preference scores
        Map<MenuCategory, Long> categoryScores =
                new EnumMap<>(MenuCategory.class);

        for (OrderOnline order : deliveredOrders) {

            Menu orderedMenu = orderedMenuMap.get(
                    order.getMenuItemId()
            );

            if (orderedMenu != null
                    && orderedMenu.getCategory() != null) {

                long quantity = order.getQuantity() == null
                        ? 0L
                        : order.getQuantity().longValue();

                categoryScores.merge(
                        orderedMenu.getCategory(),
                        quantity,
                        Long::sum
                );
            }
        }

        // Step 7: Exclude previously ordered dishes
        // and rank by category preference
        return availableMenuItems.stream()
                .filter(menu ->
                        !orderedMenuIds.contains(menu.getId())
                )
                .sorted(
                        Comparator.comparingLong(
                                (Menu menu) ->
                                        categoryScores.getOrDefault(
                                                menu.getCategory(),
                                                0L
                                        )
                        )
                        .reversed()
                        .thenComparing(
                                menu -> !Boolean.TRUE.equals(
                                        menu.getSignature()
                                )
                        )
                        .thenComparing(
                                Menu::getName,
                                String.CASE_INSENSITIVE_ORDER
                        )
                )
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // FEATURE #65: FEATURED DISHES
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> getFeaturedMenuItems() {

        return menuRepository
                .findByFeaturedTrueAndActiveTrueAndAvailableTrueOrderByFeaturedPriorityAsc()
                .stream()
                .filter(this::isVisibleBySchedule)
                .filter(this::isOrderable)
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // FEATURE #66: SEASONAL MENU
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> getSeasonalMenuItems() {

        LocalDate today = LocalDate.now();

        return menuRepository
                .findBySeasonalTrueAndActiveTrueAndAvailableTrueAndSeasonStartDateLessThanEqualAndSeasonEndDateGreaterThanEqual(
                        today,
                        today
                )
                .stream()
                .filter(this::isVisibleBySchedule)
                .filter(this::isOrderable)
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // FEATURE #67: MENU SCHEDULING
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MenuResponse> getScheduledMenuItems() {

        LocalDateTime now = LocalDateTime.now();

        return menuRepository
                .findByScheduledTrueAndActiveTrueAndAvailableTrueAndScheduleStartDateTimeLessThanEqualAndScheduleEndDateTimeGreaterThanEqual(
                        now,
                        now
                )
                .stream()
                .filter(this::isOrderable)
                .map(MenuResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // UPDATE MENU ITEM
    // ==========================================

    @Override
    @Transactional
    public MenuResponse updateMenuItem(
            Long id,
            MenuRequest request) {

        Menu menu = menuRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Menu item not found"));

        menu.setName(request.getName().trim());
        menu.setDescription(request.getDescription());
        menu.setPrice(request.getPrice());
        menu.setImageUrl(request.getImageUrl());
        menu.setCategory(request.getCategory());

        // FEATURE #58: Update spice level
        if (request.getSpiceLevel() != null) {
            menu.setSpiceLevel(request.getSpiceLevel());
        }

        // FEATURE #59: Update food details
        if (request.getIngredients() != null) {
            menu.setIngredients(request.getIngredients());
        }

        if (request.getAllergens() != null) {
            menu.setAllergens(request.getAllergens());
        }

        if (request.getServingSize() != null) {
            menu.setServingSize(request.getServingSize());
        }

        if (request.getCalories() != null) {
            menu.setCalories(request.getCalories());
        }

        // FEATURE #60: Update availability
        if (request.getAvailable() != null) {
            menu.setAvailable(request.getAvailable());
        }

        // Update active status
        if (request.getActive() != null) {
            menu.setActive(request.getActive());
        }

        // FEATURE #61: Update out-of-stock status
        if (request.getOutOfStock() != null) {
            menu.setOutOfStock(request.getOutOfStock());
        }

        // FEATURE #62: Update preparation time
        if (request.getPreparationTime() != null) {
            menu.setPreparationTime(request.getPreparationTime());
        }

        if (request.getVegetarian() != null) {
            menu.setVegetarian(request.getVegetarian());
        }

        // FEATURE #43: Update signature status
        if (request.getSignature() != null) {
            menu.setSignature(request.getSignature());
        }

        // FEATURE #65: Update featured status
        if (request.getFeatured() != null) {
            menu.setFeatured(request.getFeatured());
        }

        if (request.getFeaturedPriority() != null) {
            menu.setFeaturedPriority(request.getFeaturedPriority());
        }

        // FEATURE #66: Update seasonal status
        if (Boolean.FALSE.equals(request.getSeasonal())) {

            menu.setSeasonal(false);
            menu.setSeasonStartDate(null);
            menu.setSeasonEndDate(null);

        } else {

            if (request.getSeasonal() != null) {
                menu.setSeasonal(true);
            }

            if (request.getSeasonStartDate() != null) {
                menu.setSeasonStartDate(
                        request.getSeasonStartDate()
                );
            }

            if (request.getSeasonEndDate() != null) {
                menu.setSeasonEndDate(
                        request.getSeasonEndDate()
                );
            }

            boolean resultingSeasonal =
                    Boolean.TRUE.equals(menu.getSeasonal());

            validateSeasonalDates(
                    resultingSeasonal,
                    menu.getSeasonStartDate(),
                    menu.getSeasonEndDate()
            );
        }

        // FEATURE #67: Update menu scheduling
        if (Boolean.FALSE.equals(request.getScheduled())) {

            menu.setScheduled(false);
            menu.setScheduleStartDateTime(null);
            menu.setScheduleEndDateTime(null);

        } else {

            if (request.getScheduled() != null) {
                menu.setScheduled(true);
            }

            if (request.getScheduleStartDateTime() != null) {
                menu.setScheduleStartDateTime(
                        request.getScheduleStartDateTime()
                );
            }

            if (request.getScheduleEndDateTime() != null) {
                menu.setScheduleEndDateTime(
                        request.getScheduleEndDateTime()
                );
            }

            boolean resultingScheduled =
                    Boolean.TRUE.equals(menu.getScheduled());

            validateScheduleDates(
                    resultingScheduled,
                    menu.getScheduleStartDateTime(),
                    menu.getScheduleEndDateTime()
            );
        }

        menu.setUpdatedAt(LocalDateTime.now());

        Menu updatedMenu = menuRepository.save(menu);

        return MenuResponse.fromEntity(updatedMenu);
    }

    // ==========================================
    // DELETE MENU ITEM - SOFT DELETE
    // ==========================================

    @Override
    @Transactional
    public void deleteMenuItem(Long id) {

        Menu menu = menuRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() ->
                        new RuntimeException("Menu item not found"));

        menu.setActive(false);
        menu.setUpdatedAt(LocalDateTime.now());

        menuRepository.save(menu);
    }

    // ==========================================
    // FEATURE #66: SEASONAL DATE VALIDATION
    // ==========================================

    private void validateSeasonalDates(
            boolean seasonal,
            LocalDate startDate,
            LocalDate endDate) {

        if (!seasonal) {
            return;
        }

        if (startDate == null || endDate == null) {

            throw new IllegalArgumentException(
                    "Season start date and end date are required for seasonal dishes"
            );
        }

        if (startDate.isAfter(endDate)) {

            throw new IllegalArgumentException(
                    "Season start date cannot be after season end date"
            );
        }
    }

    // ==========================================
    // FEATURE #67: SCHEDULE DATE-TIME VALIDATION
    // ==========================================

    private void validateScheduleDates(
            boolean scheduled,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime) {

        if (!scheduled) {
            return;
        }

        if (startDateTime == null || endDateTime == null) {

            throw new IllegalArgumentException(
                    "Schedule start date-time and end date-time are required"
            );
        }

        if (startDateTime.isAfter(endDateTime)) {

            throw new IllegalArgumentException(
                    "Schedule start date-time cannot be after schedule end date-time"
            );
        }
    }

    // ==========================================
    // MODULE 3: MENU VISIBILITY VALIDATION
    // ==========================================

    private boolean isVisibleBySchedule(Menu menu) {

        return MenuAvailability.withinWindow(
                menu,
                LocalDateTime.now()
        );
    }

    // ==========================================
    // MODULE 3: MENU ORDERABILITY VALIDATION
    // ==========================================

    private boolean isOrderable(Menu menu) {

        return MenuAvailability.orderable(
                menu,
                LocalDateTime.now()
        );
    }
}
