package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryAlertResponse {
    private long totalTrackedInventoryItems;
    private int lowStockAlertCount;
    private List<StockAlertItem> lowStockAlerts;
    private List<String> unavailableMenuDishes;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StockAlertItem {
        private Long id;
        private String itemName;
        private String category;
        private BigDecimal currentQuantity;
        private BigDecimal reorderLevel;
        private String unit;
        private String severity;
        private String supplierName;
    }
}