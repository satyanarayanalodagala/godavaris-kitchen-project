package com.godavariskitchen.util;

import com.godavariskitchen.entity.Menu;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Shared visibility policy. Dates use the backend restaurant local clock. */
public final class MenuAvailability {
    private MenuAvailability() {}

    public static boolean withinWindow(Menu menu, LocalDateTime now) {
        if (Boolean.TRUE.equals(menu.getSeasonal())) {
            var start = menu.getSeasonStartDate();
            var end = menu.getSeasonEndDate();
            var today = now.toLocalDate();
            if (start == null || end == null || today.isBefore(start) || today.isAfter(end)) return false;
        }
        if (Boolean.TRUE.equals(menu.getScheduled())) {
            var start = menu.getScheduleStartDateTime();
            var end = menu.getScheduleEndDateTime();
            if (start == null || end == null || now.isBefore(start) || now.isAfter(end)) return false;
        }
        return true;
    }

    public static boolean orderable(Menu menu, LocalDateTime now) {
        return Boolean.TRUE.equals(menu.getActive()) && Boolean.TRUE.equals(menu.getAvailable())
                && !Boolean.TRUE.equals(menu.getOutOfStock()) && menu.getPrice() != null
                && menu.getPrice().compareTo(BigDecimal.ZERO) > 0 && withinWindow(menu, now);
    }
}

