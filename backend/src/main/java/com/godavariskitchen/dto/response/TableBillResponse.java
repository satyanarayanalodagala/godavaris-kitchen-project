package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TableBillResponse {

    // ==========================================
    // TABLE DETAILS
    // ==========================================

    private Long tableId;
    private String tableNumber;
    private String tableType;

    // ==========================================
    // ORDER AND ITEM COUNTS
    // ==========================================

    private Integer totalOrdersCount;
    private Integer totalItemsCount;

    // ==========================================
    // CONSOLIDATED BILL AND GST BREAKDOWN
    // ==========================================

    private BigDecimal consolidatedSubtotal;
    private BigDecimal consolidatedCgst;
    private BigDecimal consolidatedSgst;
    private BigDecimal consolidatedGrandTotal;

    // ==========================================
    // ADVANCE PAYMENT AND REMAINING BALANCE
    // ==========================================

    private BigDecimal totalAdvancePaid;
    private BigDecimal netPayableBalance;

    // ==========================================
    // DINING ORDER DETAILS
    // ==========================================

    private List<DineInOrderResponse> orders;

    // ==========================================
    // BILL GENERATION TIME — 12-HOUR FORMAT
    // ==========================================

    @JsonFormat(
            pattern = "yyyy-MM-dd hh:mm:ss a",
            locale = "en"
    )
    private LocalDateTime generatedAt;
}