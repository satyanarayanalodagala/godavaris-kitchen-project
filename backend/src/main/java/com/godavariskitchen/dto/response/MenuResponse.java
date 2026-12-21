
package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.godavariskitchen.entity.Menu;
import com.godavariskitchen.enums.MenuCategory;
import com.godavariskitchen.enums.SpiceLevel;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MenuResponse {

    private Long id;

    private String name;

    private String description;

    private BigDecimal price;

    private String imageUrl;

    private MenuCategory category;

    private SpiceLevel spiceLevel;

    // FEATURE #59: FOOD DETAILS

    private String ingredients;

    private String allergens;

    private String servingSize;

    private Integer calories;

    // FEATURE #60: AVAILABILITY STATUS

    private Boolean available;

    // FEATURE #61: OUT OF STOCK

    private Boolean outOfStock;

    // FEATURE #62: ESTIMATED PREPARATION TIME

    private Integer preparationTime;

    private Boolean vegetarian;

    // FEATURE #43: CHEF'S RECOMMENDATIONS

    private Boolean signature;

    // FEATURE #65: FEATURED DISHES

    private Boolean featured;

    private Integer featuredPriority;

    // FEATURE #66: SEASONAL MENU

    private Boolean seasonal;

    private LocalDate seasonStartDate;

    private LocalDate seasonEndDate;

    // FEATURE #67: MENU SCHEDULING

    private Boolean scheduled;

    private LocalDateTime scheduleStartDateTime;

    private LocalDateTime scheduleEndDateTime;

    private Boolean active;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public static MenuResponse fromEntity(Menu menu) {

        return MenuResponse.builder()

                .id(menu.getId())

                .name(menu.getName())

                .description(menu.getDescription())

                .price(menu.getPrice())

                .imageUrl(menu.getImageUrl())

                .category(menu.getCategory())

                .spiceLevel(menu.getSpiceLevel())

                // FEATURE #59: FOOD DETAILS

                .ingredients(menu.getIngredients())

                .allergens(menu.getAllergens())

                .servingSize(menu.getServingSize())

                .calories(menu.getCalories())

                // FEATURE #60: AVAILABILITY STATUS

                .available(menu.getAvailable())

                // FEATURE #61: OUT OF STOCK

                .outOfStock(menu.getOutOfStock())

                // FEATURE #62: ESTIMATED PREPARATION TIME

                .preparationTime(menu.getPreparationTime())

                .vegetarian(menu.getVegetarian())

                // FEATURE #43: CHEF'S RECOMMENDATIONS

                .signature(menu.getSignature())

                // FEATURE #65: FEATURED DISHES

                .featured(menu.getFeatured())

                .featuredPriority(menu.getFeaturedPriority())

                // FEATURE #66: SEASONAL MENU

                .seasonal(menu.getSeasonal())

                .seasonStartDate(menu.getSeasonStartDate())

                .seasonEndDate(menu.getSeasonEndDate())

                // FEATURE #67: MENU SCHEDULING

                .scheduled(menu.getScheduled())

                .scheduleStartDateTime(menu.getScheduleStartDateTime())

                .scheduleEndDateTime(menu.getScheduleEndDateTime())

                .active(menu.getActive())

                .createdAt(menu.getCreatedAt())

                .updatedAt(menu.getUpdatedAt())

                .build();

    }

}
