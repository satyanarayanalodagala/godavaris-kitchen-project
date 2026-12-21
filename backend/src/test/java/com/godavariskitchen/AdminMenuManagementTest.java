package com.godavariskitchen;

import com.godavariskitchen.controller.AdminMenuController;
import com.godavariskitchen.dto.request.MenuRequest;
import com.godavariskitchen.entity.Menu;
import com.godavariskitchen.enums.MenuCategory;
import com.godavariskitchen.enums.SpiceLevel;
import com.godavariskitchen.util.MenuAvailability;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AdminMenuManagementTest {
    private final LocalDateTime now = LocalDateTime.of(2026,12,9,12,0);

    private Menu available() {
        return Menu.builder().name("Test dish").category(MenuCategory.SOUPS)
                .price(new BigDecimal("120.00")).active(true).available(true).outOfStock(false).build();
    }
    @Test void availablePositivePriceIsOrderable() {
        assertTrue(MenuAvailability.orderable(available(),now));
    }
    @Test void inactiveUnavailableAndSoldOutAreNotOrderable() {
        Menu m=available();m.setActive(false);assertFalse(MenuAvailability.orderable(m,now));
        m.setActive(true);m.setAvailable(false);assertFalse(MenuAvailability.orderable(m,now));
        m.setAvailable(true);m.setOutOfStock(true);assertFalse(MenuAvailability.orderable(m,now));
    }
    @Test void nonPositivePriceIsNotOrderable() {
        Menu m=available();m.setPrice(BigDecimal.ZERO);assertFalse(MenuAvailability.orderable(m,now));
        m.setPrice(null);assertFalse(MenuAvailability.orderable(m,now));
    }
    @Test void seasonAndScheduleMustBothMatch() {
        Menu m=available();m.setSeasonal(true);
        m.setSeasonStartDate(LocalDate.of(2026,12,1));m.setSeasonEndDate(LocalDate.of(2026,12,31));
        m.setScheduled(true);m.setScheduleStartDateTime(now.plusHours(1));m.setScheduleEndDateTime(now.plusHours(3));
        assertFalse(MenuAvailability.orderable(m,now));
        assertTrue(MenuAvailability.orderable(m,now.plusHours(1)));
        assertFalse(MenuAvailability.orderable(m,now.plusHours(4)));
        m.setSeasonEndDate(now.toLocalDate().minusDays(1));
        assertFalse(MenuAvailability.orderable(m,now.plusHours(1)));
    }
    @Test void incompleteAvailabilityWindowFailsClosed() {
        Menu m=available();m.setScheduled(true);assertFalse(MenuAvailability.orderable(m,now));
        m.setScheduled(false);m.setSeasonal(true);assertFalse(MenuAvailability.orderable(m,now));
    }
    @Test void duplicateKeyIgnoresCaseAndPunctuationButKeepsCategory() {
        assertEquals(AdminMenuController.key(MenuCategory.SOUPS,"  Tomato-Soup "),AdminMenuController.key(MenuCategory.SOUPS,"tomato soup"));
        assertNotEquals(AdminMenuController.key(MenuCategory.SOUPS,"tomato soup"),AdminMenuController.key(MenuCategory.SNACKS,"tomato soup"));
    }
    @Test void imagePathsRejectRemoteAndTraversal() {
        assertDoesNotThrow(()->AdminMenuController.validateImage("assets/images/menu/SOUPS/tomato-soup.png"));
        assertDoesNotThrow(()->AdminMenuController.validateImage("/uploads/soup.jpg"));
        assertThrows(ResponseStatusException.class,()->AdminMenuController.validateImage("https://example.com/soup.png"));
        assertThrows(ResponseStatusException.class,()->AdminMenuController.validateImage("assets/images/../../secret.png"));
    }
    @Test void requestRequiresVerifiedClassificationAndValidPrice() {
        MenuRequest r=new MenuRequest();r.setName("Soup");r.setCategory(MenuCategory.SOUPS);
        r.setPrice(BigDecimal.ZERO);assertThrows(ResponseStatusException.class,()->AdminMenuController.validate(r));
        r.setPrice(new BigDecimal("120.00"));r.setSpiceLevel(SpiceLevel.MILD);
        r.setActive(true);r.setAvailable(true);r.setOutOfStock(false);r.setSignature(false);
        r.setFeatured(false);r.setSeasonal(false);r.setScheduled(false);
        assertThrows(ResponseStatusException.class,()->AdminMenuController.validate(r));
        r.setVegetarian(true);assertDoesNotThrow(()->AdminMenuController.validate(r));
        r.setSeasonal(true);assertThrows(ResponseStatusException.class,()->AdminMenuController.validate(r));
    }
}
