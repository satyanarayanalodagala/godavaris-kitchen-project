package com.godavariskitchen.service;

import java.util.List;

import com.godavariskitchen.dto.request.RestaurantTableRequest;
import com.godavariskitchen.dto.request.RestaurantTableStatusUpdateRequest;
import com.godavariskitchen.dto.response.RestaurantTableResponse;
import com.godavariskitchen.entity.RestaurantTable;
import com.godavariskitchen.enums.TableStatus;
import com.godavariskitchen.enums.TableType;

public interface RestaurantTableService {

    // Admin / Manager: Create a new physical dining table with TableType
    RestaurantTableResponse createTable(RestaurantTableRequest request);

    // Admin / Manager: Get all tables with optional status, tableType, and capacity filters
    List<RestaurantTableResponse> getAllTables(TableStatus status, TableType tableType, Integer minCapacity);

    // Get table details by ID
    RestaurantTableResponse getTableById(Long id);

    // Filter tables strictly by TableType
    List<RestaurantTableResponse> getTablesByType(TableType tableType);

    // Admin / Manager: Update table configuration (tableNumber, capacity, tableType, location)
    RestaurantTableResponse updateTable(Long id, RestaurantTableRequest request);

    // Admin / Manager / Staff: Update table operational status
    RestaurantTableResponse updateTableStatus(Long id, RestaurantTableStatusUpdateRequest request);

    // Admin / Manager: Deactivate (soft delete) a table
    void deleteTable(Long id);

    // Customer / Public: View all active & available tables with optional type and capacity filters
    List<RestaurantTableResponse> getAvailableTables(TableType tableType, Integer minCapacity);

    // ==========================================
    // FEATURE #86: AUTO TABLE ALLOCATION
    // ==========================================

    // Internal service lookup: Finds best-fit available physical table entity matching type & capacity
    RestaurantTable findBestFitTable(TableType tableType, Integer guestCount);

    // Public / Staff preview: Previews the optimal auto-allocated table suggestion without persisting
    RestaurantTableResponse previewAutoAllocation(TableType tableType, Integer guestCount);

    // ==========================================
    // FEATURE #87: SEAT CAPACITY VALIDATION
    // ==========================================

    // Validates whether the table can accommodate the requested guest count
    boolean validateTableCapacity(Long tableId, Integer guestCount);

    // ==========================================
    // FEATURE #101: VIP TABLES
    // ==========================================

    // Fetches active VIP tables with optional availability and minimum capacity filters
    List<RestaurantTableResponse> getVipTables(Boolean availableOnly, Integer minCapacity);

    // ==========================================
    // FEATURE #102: OUTDOOR TABLES
    // ==========================================

    // Fetches active Outdoor/Patio tables with optional availability and minimum capacity filters
    List<RestaurantTableResponse> getOutdoorTables(Boolean availableOnly, Integer minCapacity);
}