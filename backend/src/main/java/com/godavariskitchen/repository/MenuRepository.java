
package com.godavariskitchen.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.Menu;
import com.godavariskitchen.enums.MenuCategory;

@Repository
public interface MenuRepository extends JpaRepository<Menu, Long> {

    // ==========================================
    // ACTIVE MENU ITEMS
    // ==========================================

    List<Menu> findByActiveTrue();

    List<Menu> findByActiveTrueOrderByNameAsc();

    // ==========================================
    // AVAILABLE MENU ITEMS
    // ==========================================

    List<Menu> findByAvailableTrueAndActiveTrue();

    List<Menu> findByActiveTrueAndAvailableTrueOrderByNameAsc();

    // ==========================================
    // GET ACTIVE MENU ITEM BY ID
    // ==========================================

    Optional<Menu> findByIdAndActiveTrue(Long id);

    // ==========================================
    // FEATURE #63: FIND ACTIVE MENU ITEMS BY IDS
    // ==========================================

    List<Menu> findByIdInAndActiveTrue(List<Long> ids);

    // ==========================================
    // VEGETARIAN MENU ITEMS
    // ==========================================

    List<Menu> findByVegetarianTrueAndActiveTrue();

    List<Menu> findByVegetarianTrueAndActiveTrueAndAvailableTrueOrderByNameAsc();

    // ==========================================
    // FEATURE #57: NON-VEGETARIAN MENU ITEMS
    // ==========================================

    List<Menu> findByVegetarianFalseAndActiveTrue();

    // ==========================================
    // SEARCH MENU ITEMS BY NAME
    // ==========================================

    List<Menu> findByNameContainingIgnoreCaseAndActiveTrue(
            String name
    );

    List<Menu> findByNameContainingIgnoreCaseAndActiveTrueAndAvailableTrueOrderByNameAsc(
            String name
    );

    // ==========================================
    // CATEGORY
    // ==========================================

    List<Menu> findByCategoryAndActiveTrue(
            MenuCategory category
    );

    List<Menu> findByCategoryAndActiveTrueAndAvailableTrue(
            MenuCategory category
    );

    List<Menu> findByCategoryAndActiveTrueAndAvailableTrueOrderByNameAsc(
            MenuCategory category
    );

    // ==========================================
    // FEATURE #43: CHEF'S RECOMMENDATION
    // ==========================================

    // All active signature dishes, including unavailable ones
    List<Menu> findBySignatureTrueAndActiveTrue();

    // Active and available signature dishes
    List<Menu> findBySignatureTrueAndActiveTrueAndAvailableTrue();

    // Active and available signature dishes, alphabetically
    List<Menu> findBySignatureTrueAndActiveTrueAndAvailableTrueOrderByNameAsc();

    // ==========================================
    // FEATURE #65: FEATURED DISHES
    // ==========================================

    List<Menu> findByFeaturedTrueAndActiveTrueAndAvailableTrueOrderByFeaturedPriorityAsc();

    // ==========================================
    // FEATURE #66: SEASONAL MENU
    // ==========================================

    List<Menu> findBySeasonalTrueAndActiveTrueAndAvailableTrueAndSeasonStartDateLessThanEqualAndSeasonEndDateGreaterThanEqual(
            LocalDate currentDate,
            LocalDate currentDateForEnd
    );

    // ==========================================
    // FEATURE #67: MENU SCHEDULING
    // ==========================================

    List<Menu> findByScheduledTrueAndActiveTrueAndAvailableTrueAndScheduleStartDateTimeLessThanEqualAndScheduleEndDateTimeGreaterThanEqual(
            LocalDateTime currentDateTimeForStart,
            LocalDateTime currentDateTimeForEnd
    );

    // ==========================================
    // FEATURE #68: SORT MENU ITEMS BY PRICE
    // ==========================================

    List<Menu> findByActiveTrueOrderByPriceAsc();

    List<Menu> findByActiveTrueOrderByPriceDesc();

}
