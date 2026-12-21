
package com.godavariskitchen.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.godavariskitchen.enums.MenuCategory;
import com.godavariskitchen.enums.SpiceLevel;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MenuRequest {

    @NotBlank(message = "Menu name is required")
    @Size(
            max = 150,
            message = "Menu name must not exceed 150 characters"
    )
    private String name;

    @Size(
            max = 1000,
            message = "Description must not exceed 1000 characters"
    )
    private String description;

    @NotNull(message = "Price is required")
    @DecimalMin(
            value = "0.01",
            message = "Price must be greater than 0"
    )
    @Digits(
            integer = 8,
            fraction = 2,
            message = "Price must have up to 8 integer digits and 2 decimal places"
    )
    private BigDecimal price;

    @Size(
            max = 500,
            message = "Image URL must not exceed 500 characters"
    )
    private String imageUrl;

    @NotNull(message = "Category is required")
    private MenuCategory category;

    @NotNull(message = "Spice level is required")
    private SpiceLevel spiceLevel;

    // FEATURE #59: FOOD DETAILS

    private String ingredients;

    private String allergens;

    @Size(
            max = 100,
            message = "Serving size must not exceed 100 characters"
    )
    private String servingSize;

    @Min(
            value = 0,
            message = "Calories cannot be negative"
    )
    private Integer calories;

    // FEATURE #60: AVAILABILITY STATUS

    private Boolean available;

    // FEATURE #61: OUT OF STOCK

    private Boolean outOfStock;

    // MENU ACTIVE STATUS

    private Boolean active;

    // FEATURE #62: ESTIMATED PREPARATION TIME

    @Min(
            value = 1,
            message = "Preparation time must be at least 1 minute"
    )
    private Integer preparationTime;

    private Boolean vegetarian;

    // FEATURE #43: CHEF'S RECOMMENDATIONS

    private Boolean signature;

    // FEATURE #65: FEATURED DISHES

    private Boolean featured;

    @Min(
            value = 0,
            message = "Featured priority cannot be negative"
    )
    private Integer featuredPriority;

    // FEATURE #66: SEASONAL MENU

    private Boolean seasonal;

    private LocalDate seasonStartDate;

    private LocalDate seasonEndDate;

    // FEATURE #67: MENU SCHEDULING

    private Boolean scheduled;

    private LocalDateTime scheduleStartDateTime;

    private LocalDateTime scheduleEndDateTime;

}
