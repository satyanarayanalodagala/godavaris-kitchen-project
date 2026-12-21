package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.RestaurantTableRequest;
import com.godavariskitchen.dto.request.RestaurantTableStatusUpdateRequest;
import com.godavariskitchen.dto.response.ApiResponse;
import com.godavariskitchen.dto.response.RestaurantTableResponse;
import com.godavariskitchen.enums.TableStatus;
import com.godavariskitchen.enums.TableType;
import com.godavariskitchen.service.RestaurantTableService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/tables")
public class RestaurantTableController {

    private final RestaurantTableService tableService;

    public RestaurantTableController(RestaurantTableService tableService) {
        this.tableService = tableService;
    }

    // ==========================================
    // 1. FEATURE #84: REGISTER DINING TABLE
    // ==========================================
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER')")
    public ResponseEntity<ApiResponse<RestaurantTableResponse>> createTable(
            @Valid @RequestBody RestaurantTableRequest request) {

        RestaurantTableResponse response = tableService.createTable(request);
        return new ResponseEntity<>(
                ApiResponse.<RestaurantTableResponse>builder()
                        .success(true)
                        .message("Dining table registered successfully")
                        .data(response)
                        .build(),
                HttpStatus.CREATED
        );
    }

    // ==========================================
    // 2. FEATURE #85: GET ALL TABLES (WITH FILTERING)
    // ==========================================
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<List<RestaurantTableResponse>>> getAllTables(
            @RequestParam(required = false) TableStatus status,
            @RequestParam(required = false) TableType tableType,
            @RequestParam(required = false) Integer minCapacity) {

        List<RestaurantTableResponse> tables = tableService.getAllTables(status, tableType, minCapacity);
        return ResponseEntity.ok(
                ApiResponse.<List<RestaurantTableResponse>>builder()
                        .success(true)
                        .message("Tables retrieved successfully")
                        .data(tables)
                        .build()
        );
    }

    // ==========================================
    // 3. AVAILABLE TABLES (PUBLIC / CUSTOMER / STAFF)
    // ==========================================
    @GetMapping("/available")
    public ResponseEntity<ApiResponse<List<RestaurantTableResponse>>> getAvailableTables(
            @RequestParam(required = false) TableType tableType,
            @RequestParam(required = false) Integer minCapacity) {

        List<RestaurantTableResponse> tables = tableService.getAvailableTables(tableType, minCapacity);
        return ResponseEntity.ok(
                ApiResponse.<List<RestaurantTableResponse>>builder()
                        .success(true)
                        .message("Available tables retrieved successfully")
                        .data(tables)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #101: VIP TABLES
    // ==========================================
    @GetMapping("/vip")
    public ResponseEntity<ApiResponse<List<RestaurantTableResponse>>> getVipTables(
            @RequestParam(required = false) Boolean availableOnly,
            @RequestParam(required = false) Integer minCapacity) {

        List<RestaurantTableResponse> tables = tableService.getVipTables(availableOnly, minCapacity);
        return ResponseEntity.ok(
                ApiResponse.<List<RestaurantTableResponse>>builder()
                        .success(true)
                        .message("VIP tables retrieved successfully")
                        .data(tables)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #102: OUTDOOR TABLES
    // ==========================================
    @GetMapping("/outdoor")
    public ResponseEntity<ApiResponse<List<RestaurantTableResponse>>> getOutdoorTables(
            @RequestParam(required = false) Boolean availableOnly,
            @RequestParam(required = false) Integer minCapacity) {

        List<RestaurantTableResponse> tables = tableService.getOutdoorTables(availableOnly, minCapacity);
        return ResponseEntity.ok(
                ApiResponse.<List<RestaurantTableResponse>>builder()
                        .success(true)
                        .message("Outdoor tables retrieved successfully")
                        .data(tables)
                        .build()
        );
    }

    // ==========================================
    // 4. FILTER BY TABLE TYPE
    // ==========================================
    @GetMapping("/types/{tableType}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<List<RestaurantTableResponse>>> getTablesByType(
            @PathVariable TableType tableType) {

        List<RestaurantTableResponse> tables = tableService.getTablesByType(tableType);
        return ResponseEntity.ok(
                ApiResponse.<List<RestaurantTableResponse>>builder()
                        .success(true)
                        .message("Tables of type " + tableType + " retrieved successfully")
                        .data(tables)
                        .build()
        );
    }

    // ==========================================
    // 5. GET TABLE BY ID
    // ==========================================
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<RestaurantTableResponse>> getTableById(@PathVariable Long id) {

        RestaurantTableResponse table = tableService.getTableById(id);
        return ResponseEntity.ok(
                ApiResponse.<RestaurantTableResponse>builder()
                        .success(true)
                        .message("Table details retrieved successfully")
                        .data(table)
                        .build()
        );
    }

    // ==========================================
    // 6. UPDATE TABLE DETAILS
    // ==========================================
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER')")
    public ResponseEntity<ApiResponse<RestaurantTableResponse>> updateTable(
            @PathVariable Long id,
            @Valid @RequestBody RestaurantTableRequest request) {

        RestaurantTableResponse updated = tableService.updateTable(id, request);
        return ResponseEntity.ok(
                ApiResponse.<RestaurantTableResponse>builder()
                        .success(true)
                        .message("Table updated successfully")
                        .data(updated)
                        .build()
        );
    }

    // ==========================================
    // 7. UPDATE TABLE STATUS
    // ==========================================
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<RestaurantTableResponse>> updateTableStatus(
            @PathVariable Long id,
            @Valid @RequestBody RestaurantTableStatusUpdateRequest request) {

        RestaurantTableResponse updated = tableService.updateTableStatus(id, request);
        return ResponseEntity.ok(
                ApiResponse.<RestaurantTableResponse>builder()
                        .success(true)
                        .message("Table status updated successfully")
                        .data(updated)
                        .build()
        );
    }

    // ==========================================
    // 8. SOFT-DELETE / DEACTIVATE TABLE
    // ==========================================
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER')")
    public ResponseEntity<ApiResponse<Void>> deleteTable(@PathVariable Long id) {

        tableService.deleteTable(id);
        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("Table deactivated successfully")
                        .data(null)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #87: SEAT CAPACITY VALIDATION
    // ==========================================
    @GetMapping("/{id}/validate-capacity")
    public ResponseEntity<ApiResponse<Boolean>> validateCapacity(
            @PathVariable Long id,
            @RequestParam Integer guestCount) {

        boolean isValid = tableService.validateTableCapacity(id, guestCount);
        return ResponseEntity.ok(
                ApiResponse.<Boolean>builder()
                        .success(true)
                        .message("Guest count is within table capacity")
                        .data(isValid)
                        .build()
        );
    }
}