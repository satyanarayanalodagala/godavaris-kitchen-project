
package com.godavariskitchen.controller;

import com.godavariskitchen.dto.request.MenuRequest;
import com.godavariskitchen.dto.response.MenuResponse;
import com.godavariskitchen.entity.AuditLog;
import com.godavariskitchen.entity.Menu;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.enums.MenuCategory;
import com.godavariskitchen.enums.OrderStatus;
import com.godavariskitchen.enums.Role;
import com.godavariskitchen.enums.SpiceLevel;
import com.godavariskitchen.security.CustomUserDetails;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/admin/menu-management")
@PreAuthorize("hasRole('ADMIN')")
public class AdminMenuController {

    private final EntityManager em;

    public AdminMenuController(EntityManager em) {
        this.em = em;
    }

    public record Catalogue(
        List<MenuResponse> items,
        List<MenuCategory> categories,
        List<SpiceLevel> spiceLevels,
        Map<Long, Long> deliveredUnits,
        LocalDateTime asOf
    ) {}

    public record Edit(
        @NotNull LocalDateTime expectedUpdatedAt,
        @NotNull @Valid MenuRequest item
    ) {}

    public record PriceChange(
        @NotNull @Positive Long id,
        @NotNull LocalDateTime expectedUpdatedAt,
        @NotNull
        @DecimalMin("0.01")
        @Digits(integer = 8, fraction = 2)
        BigDecimal price
    ) {}

    public record PriceBatch(
        @NotEmpty
        @Size(max = 250)
        List<@NotNull @Valid PriceChange> items
    ) {}

    public record ImportItem(
        @NotBlank @Size(max = 100) String name,
        @NotNull MenuCategory category,
        @NotNull
        @DecimalMin("0.01")
        @Digits(integer = 8, fraction = 2)
        BigDecimal price,
        @NotBlank @Size(max = 500) String imageUrl,
        @NotNull Boolean vegetarian
    ) {}

    public record ImportBatch(
        @NotEmpty
        @Size(max = 250)
        List<@NotNull @Valid ImportItem> items,
        @NotNull Boolean publish
    ) {}

    public record ImportResult(
        int created,
        int skipped
    ) {}

    // =====================================================
    // GET COMPLETE MENU CATALOGUE
    // =====================================================

    @GetMapping
    @Transactional(readOnly = true)
    public Catalogue catalogue() {

        List<MenuResponse> items = em.createQuery(
                "select m from Menu m order by m.name, m.id",
                Menu.class
            )
            .getResultList()
            .stream()
            .map(MenuResponse::fromEntity)
            .toList();

        Map<Long, Long> units = new HashMap<>();

        for (Object[] r : em.createQuery("""
            select i.menu.id, sum(i.quantity) from OrderItem i
            where i.order.status = :status and i.menu is not null
            group by i.menu.id
            """, Object[].class)
            .setParameter("status", OrderStatus.DELIVERED)
            .getResultList()) {

            units.put(
                (Long) r[0],
                ((Number) r[1]).longValue()
            );
        }

        return new Catalogue(
            items,
            List.of(MenuCategory.values()),
            List.of(SpiceLevel.values()),
            units,
            LocalDateTime.now()
        );
    }

    // =====================================================
    // CREATE NEW MENU ITEM
    // =====================================================

    @PostMapping
    @Transactional
    public MenuResponse create(
        @Valid @RequestBody MenuRequest request,
        @AuthenticationPrincipal CustomUserDetails principal
    ) {

        User admin = admin(principal);

        lockCatalogueWrites();

        validate(request);

        ensureUnique(
            request.getCategory(),
            request.getName(),
            null
        );

        Menu menu = new Menu();

        apply(menu, request);

        em.persist(menu);
        em.flush();

        audit(
            admin,
            "ADMIN_MENU_CREATED",
            menu.getId(),
            menu.getName()
        );

        return MenuResponse.fromEntity(menu);
    }

    // =====================================================
    // EDIT EXISTING MENU ITEM
    // =====================================================

    @PutMapping("/{id}")
    @Transactional
    public MenuResponse edit(
        @PathVariable Long id,
        @Valid @RequestBody Edit request,
        @AuthenticationPrincipal CustomUserDetails principal
    ) {

        User admin = admin(principal);

        lockCatalogueWrites();

        Menu menu = locked(
            id,
            request.expectedUpdatedAt()
        );

        validate(
            request.item(),
            Objects.equals(
                menu.getImageUrl(),
                request.item().getImageUrl()
            )
        );

        ensureUnique(
            request.item().getCategory(),
            request.item().getName(),
            id
        );

        BigDecimal old = menu.getPrice();

        apply(menu, request.item());

        em.flush();

        audit(
            admin,
            "ADMIN_MENU_UPDATED",
            id,
            menu.getName()
                + " | price: " + old
                + " -> " + menu.getPrice()
                + " | active=" + menu.getActive()
                + " | available=" + menu.getAvailable()
                + " | sold out=" + menu.getOutOfStock()
        );

        return MenuResponse.fromEntity(menu);
    }

    // =====================================================
    // NEW: SAFE DELETE / DEACTIVATE MENU ITEM
    // =====================================================

    @DeleteMapping("/{id}")
    @Transactional
    public Map<String, Object> deleteDish(
        @PathVariable Long id,
        @RequestParam("expectedUpdatedAt") String expectedUpdatedAt,
        @AuthenticationPrincipal CustomUserDetails principal
    ) {

        User admin = admin(principal);

        if (id == null || id <= 0) {
            throw bad("Invalid menu item ID.");
        }

        LocalDateTime expected;

        try {
            expected = LocalDateTime.parse(expectedUpdatedAt);
        } catch (java.time.format.DateTimeParseException e) {
            throw bad("Invalid menu update timestamp.");
        }

        lockCatalogueWrites();

        Menu menu = locked(id, expected);

        String dishName = menu.getName();

        // Check all existing orders, not just delivered orders.
        Long orderCount = em.createQuery(
                "select count(i) from OrderItem i "
                    + "where i.menu.id = :menuId",
                Long.class
            )
            .setParameter("menuId", id)
            .getSingleResult();

        // Preserve the database record and its relationships.
        menu.setActive(false);
        menu.setAvailable(false);
        menu.setFeatured(false);
        menu.setFeaturedPriority(0);

        em.flush();

        audit(
            admin,
            "ADMIN_MENU_DEACTIVATED",
            id,
            dishName
                + " | removed from live menu"
                + " | order references=" + orderCount
        );

        return Map.of(
            "id", id,
            "deleted", false,
            "deactivated", true,
            "orderReferences", orderCount,
            "message", dishName
                + " removed from the live menu successfully."
        );
    }

    // =====================================================
    // BULK PRICE UPDATE
    // =====================================================

    @PatchMapping("/prices")
    @Transactional
    public Map<String, Integer> prices(
        @Valid @RequestBody PriceBatch request,
        @AuthenticationPrincipal CustomUserDetails principal
    ) {

        User admin = admin(principal);

        Set<Long> ids = new HashSet<>();

        for (PriceChange p : request.items()) {

            if (!ids.add(p.id())) {
                throw bad("Duplicate menu ID in batch.");
            }
        }

        // Consistent lock order.
        // The entire batch rolls back if any row is stale.

        for (PriceChange p : request.items()
                .stream()
                .sorted(Comparator.comparing(PriceChange::id))
                .toList()) {

            Menu m = locked(
                p.id(),
                p.expectedUpdatedAt()
            );

            BigDecimal old = m.getPrice();

            m.setPrice(p.price());

            audit(
                admin,
                "ADMIN_MENU_PRICE_CHANGED",
                m.getId(),
                m.getName()
                    + " | " + old
                    + " -> " + p.price()
            );
        }

        em.flush();

        return Map.of(
            "updated",
            request.items().size()
        );
    }

    // =====================================================
    // IMPORT CATALOGUE DISHES
    // =====================================================

    @PostMapping("/import")
    @Transactional
    public ImportResult importCatalogue(
        @Valid @RequestBody ImportBatch request,
        @AuthenticationPrincipal CustomUserDetails principal
    ) {

        User admin = admin(principal);

        lockCatalogueWrites();

        Set<String> known = new HashSet<>();

        for (Menu m : em.createQuery(
                "select m from Menu m",
                Menu.class
            ).getResultList()) {

            known.add(
                key(m.getCategory(), m.getName())
            );
        }

        int added = 0;
        int skipped = 0;

        for (ImportItem item : request.items()) {

            validateImage(item.imageUrl());

            if (!known.add(
                    key(item.category(), item.name())
                )) {

                skipped++;
                continue;
            }

            Menu m = Menu.builder()
                .name(item.name().trim())
                .category(item.category())
                .price(item.price())
                .imageUrl(item.imageUrl())
                .vegetarian(item.vegetarian())
                .spiceLevel(SpiceLevel.MEDIUM)
                .active(request.publish())
                .available(request.publish())
                .outOfStock(false)
                .build();

            em.persist(m);
            em.flush();

            audit(
                admin,
                "ADMIN_MENU_IMPORTED",
                m.getId(),
                m.getName()
                    + " | published=" + request.publish()
            );

            added++;
        }

        return new ImportResult(added, skipped);
    }

    // =====================================================
    // ADMIN AUTHORIZATION
    // =====================================================

    private User admin(CustomUserDetails principal) {

        User user = principal == null
            ? null
            : principal.getUser();

        if (user == null
                || user.getId() == null
                || user.getRole() != Role.ADMIN) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Administrator required."
            );
        }

        return em.getReference(
            User.class,
            user.getId()
        );
    }

    // =====================================================
    // CATALOGUE WRITE LOCK
    // =====================================================

    private void lockCatalogueWrites() {

        em.createQuery(
                "select u from com.godavariskitchen.entity.User u "
                    + "where u.role = :role order by u.id",
                User.class
            )
            .setParameter("role", Role.ADMIN)
            .setMaxResults(1)
            .setLockMode(LockModeType.PESSIMISTIC_WRITE)
            .getResultList();
    }

    // =====================================================
    // LOCK MENU ITEM AND CHECK CONCURRENT UPDATES
    // =====================================================

    private Menu locked(
        Long id,
        LocalDateTime expected
    ) {

        Menu m = em.find(
            Menu.class,
            id,
            LockModeType.PESSIMISTIC_WRITE
        );

        if (m == null) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Menu item not found."
            );
        }

        if (!Objects.equals(m.getUpdatedAt(), expected)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This item changed. Refresh and try again."
            );
        }

        return m;
    }

    // =====================================================
    // PREVENT DUPLICATE MENU ITEMS
    // =====================================================

    private void ensureUnique(
        MenuCategory category,
        String name,
        Long id
    ) {

        boolean exists = em.createQuery(
                "select m from Menu m where m.category = :category",
                Menu.class
            )
            .setParameter("category", category)
            .getResultList()
            .stream()
            .anyMatch(m ->
                !Objects.equals(m.getId(), id)
                    && key(category, m.getName())
                        .equals(key(category, name))
            );

        if (exists) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "An item with this name and category already exists. "
                    + "Edit it instead."
            );
        }
    }

    // =====================================================
    // NORMALIZE MENU NAME FOR DUPLICATE CHECKING
    // =====================================================

    public static String key(
        MenuCategory category,
        String name
    ) {

        return category.name()
            + ":"
            + name.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
    }

    // =====================================================
    // IMAGE PATH VALIDATION
    // Supports normal spaces and encoded spaces (%20).
    // =====================================================

    public static void validateImage(String image) {

        if (image == null || image.isBlank()) {
            return;
        }

        String normalized = image.replace("%20", " ");

        boolean validPath = normalized.matches(
            "/?(assets/images/|uploads/)"
                + "[A-Za-z0-9_./ -]+"
                + "\\.(?i:png|jpg|jpeg|webp|gif|svg)"
        );

        if (!validPath
                || normalized.contains("..")
                || normalized.contains("//")
                || normalized.contains("%")) {

            throw bad(
                "Use a local assets/images/ or uploads/ image path."
            );
        }
    }

    // =====================================================
    // VALIDATE MENU REQUEST
    // =====================================================

    public static void validate(MenuRequest r) {
        validate(r, false);
    }

    private static void validate(
        MenuRequest r,
        boolean preserveImage
    ) {

        if (r.getName() == null
                || r.getName().isBlank()
                || r.getName().trim().length() > 100
                || r.getCategory() == null
                || r.getPrice() == null
                || r.getPrice().compareTo(BigDecimal.ZERO) <= 0) {

            throw bad(
                "Name (up to 100 characters), category "
                    + "and a positive price are required."
            );
        }

        if (r.getVegetarian() == null
                || r.getActive() == null
                || r.getAvailable() == null
                || r.getOutOfStock() == null
                || r.getSignature() == null
                || r.getFeatured() == null
                || r.getSeasonal() == null
                || r.getScheduled() == null
                || r.getSpiceLevel() == null) {

            throw bad(
                "Complete all menu classification and visibility fields."
            );
        }

        if (!preserveImage) {
            validateImage(r.getImageUrl());
        }

        if (Boolean.TRUE.equals(r.getSeasonal())
                && (
                    r.getSeasonStartDate() == null
                    || r.getSeasonEndDate() == null
                    || r.getSeasonStartDate()
                        .isAfter(r.getSeasonEndDate())
                )) {

            throw bad("Select a valid season date range.");
        }

        if (Boolean.TRUE.equals(r.getScheduled())
                && (
                    r.getScheduleStartDateTime() == null
                    || r.getScheduleEndDateTime() == null
                    || !r.getScheduleStartDateTime()
                        .isBefore(r.getScheduleEndDateTime())
                )) {

            throw bad("Select a valid schedule start and end.");
        }

        if ((r.getIngredients() != null
                && r.getIngredients().length() > 5000)
                || (r.getAllergens() != null
                && r.getAllergens().length() > 5000)) {

            throw bad(
                "Ingredients and allergens must not exceed "
                    + "5000 characters each."
            );
        }
    }

    // =====================================================
    // APPLY REQUEST FIELDS TO MENU ENTITY
    // =====================================================

    private void apply(
        Menu m,
        MenuRequest r
    ) {

        m.setName(r.getName().trim());
        m.setDescription(r.getDescription());
        m.setCategory(r.getCategory());

        m.setPrice(r.getPrice());
        m.setImageUrl(r.getImageUrl());
        m.setSpiceLevel(r.getSpiceLevel());

        m.setIngredients(r.getIngredients());
        m.setAllergens(r.getAllergens());
        m.setServingSize(r.getServingSize());

        m.setCalories(r.getCalories());
        m.setPreparationTime(r.getPreparationTime());
        m.setVegetarian(r.getVegetarian());

        m.setActive(r.getActive());

        m.setAvailable(
            r.getActive() && r.getAvailable()
        );

        m.setOutOfStock(r.getOutOfStock());

        m.setSignature(r.getSignature());
        m.setFeatured(r.getFeatured());

        m.setFeaturedPriority(
            r.getFeaturedPriority() == null
                ? 0
                : r.getFeaturedPriority()
        );

        m.setSeasonal(r.getSeasonal());

        m.setSeasonStartDate(
            r.getSeasonal()
                ? r.getSeasonStartDate()
                : null
        );

        m.setSeasonEndDate(
            r.getSeasonal()
                ? r.getSeasonEndDate()
                : null
        );

        m.setScheduled(r.getScheduled());

        m.setScheduleStartDateTime(
            r.getScheduled()
                ? r.getScheduleStartDateTime()
                : null
        );

        m.setScheduleEndDateTime(
            r.getScheduled()
                ? r.getScheduleEndDateTime()
                : null
        );
    }

    // =====================================================
    // ADMIN AUDIT LOG
    // =====================================================

    private void audit(
        User admin,
        String action,
        Long id,
        String description
    ) {

        em.persist(
            AuditLog.builder()
                .user(admin)
                .action(action)
                .entityType("MENU_ITEM")
                .entityId(id.toString())
                .description(description)
                .status("SUCCESS")
                .build()
        );
    }

    // =====================================================
    // BAD REQUEST EXCEPTION
    // =====================================================

    private static ResponseStatusException bad(
        String message
    ) {

        return new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            message
        );
    }

    // =====================================================
    // EXCEPTION HANDLER
    // =====================================================

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handle(
        ResponseStatusException e
    ) {

        return ResponseEntity
            .status(e.getStatusCode())
            .body(
                Map.of(
                    "message",
                    Objects.toString(
                        e.getReason(),
                        "Request failed."
                    )
                )
            );
    }
}
