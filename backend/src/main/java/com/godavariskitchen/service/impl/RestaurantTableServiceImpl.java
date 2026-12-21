package com.godavariskitchen.service.impl;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.RestaurantTableRequest;
import com.godavariskitchen.dto.request.RestaurantTableStatusUpdateRequest;
import com.godavariskitchen.dto.response.RestaurantTableResponse;
import com.godavariskitchen.entity.RestaurantTable;
import com.godavariskitchen.enums.TableStatus;
import com.godavariskitchen.enums.TableType;
import com.godavariskitchen.exception.DuplicateResourceException;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.RestaurantTableRepository;
import com.godavariskitchen.service.RestaurantTableService;

@Service
public class RestaurantTableServiceImpl implements RestaurantTableService {

    private final RestaurantTableRepository tableRepository;

    public RestaurantTableServiceImpl(RestaurantTableRepository tableRepository) {
        this.tableRepository = tableRepository;
    }

    @Override
    @Transactional
    public RestaurantTableResponse createTable(RestaurantTableRequest request) {

        String trimmedNumber = request.getTableNumber().trim();

        if (tableRepository.existsByTableNumberIgnoreCase(trimmedNumber)) {
            throw new DuplicateResourceException("Table with number '" + trimmedNumber + "' already exists");
        }

        TableStatus initialStatus = request.getStatus() != null ? request.getStatus() : TableStatus.AVAILABLE;
        TableType assignedType = request.getTableType() != null ? request.getTableType() : TableType.STANDARD;

        RestaurantTable table = RestaurantTable.builder()
                .tableNumber(trimmedNumber)
                .capacity(request.getCapacity())
                .tableType(assignedType)
                .status(initialStatus)
                .locationDescription(request.getLocationDescription() != null ? request.getLocationDescription().trim() : null)
                .active(true)
                .build();

        // In case builder didn't set it due to Lombok processing
        table.setTableType(assignedType);

        RestaurantTable saved = tableRepository.save(table);
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RestaurantTableResponse> getAllTables(TableStatus status, TableType tableType, Integer minCapacity) {

        List<RestaurantTable> tables = tableRepository.findByActiveTrue();

        return tables.stream()
                .filter(t -> status == null || t.getStatus() == status)
                .filter(t -> tableType == null || t.getTableType() == tableType)
                .filter(t -> minCapacity == null || t.getCapacity() >= minCapacity)
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public RestaurantTableResponse getTableById(Long id) {

        RestaurantTable table = tableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant table not found with ID: " + id));

        return mapToResponse(table);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RestaurantTableResponse> getTablesByType(TableType tableType) {

        return tableRepository.findByActiveTrue().stream()
                .filter(t -> t.getTableType() == tableType)
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public RestaurantTableResponse updateTable(Long id, RestaurantTableRequest request) {

        RestaurantTable table = tableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant table not found with ID: " + id));

        String trimmedNumber = request.getTableNumber().trim();

        if (!table.getTableNumber().equalsIgnoreCase(trimmedNumber) &&
                tableRepository.existsByTableNumberIgnoreCase(trimmedNumber)) {
            throw new DuplicateResourceException("Table with number '" + trimmedNumber + "' already exists");
        }

        table.setTableNumber(trimmedNumber);
        table.setCapacity(request.getCapacity());

        if (request.getTableType() != null) {
            table.setTableType(request.getTableType());
        }

        if (request.getStatus() != null) {
            table.setStatus(request.getStatus());
        }

        if (request.getLocationDescription() != null) {
            table.setLocationDescription(request.getLocationDescription().trim());
        }

        RestaurantTable updated = tableRepository.save(table);
        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public RestaurantTableResponse updateTableStatus(Long id, RestaurantTableStatusUpdateRequest request) {

        RestaurantTable table = tableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant table not found with ID: " + id));

        table.setStatus(request.getStatus());

        RestaurantTable updated = tableRepository.save(table);
        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public void deleteTable(Long id) {

        RestaurantTable table = tableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant table not found with ID: " + id));

        table.setActive(false);
        tableRepository.save(table);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RestaurantTableResponse> getAvailableTables(TableType tableType, Integer minCapacity) {

        return tableRepository.findByActiveTrue().stream()
                .filter(t -> t.getStatus() == TableStatus.AVAILABLE)
                .filter(t -> tableType == null || t.getTableType() == tableType)
                .filter(t -> minCapacity == null || t.getCapacity() >= minCapacity)
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // =========================================================================
    // FEATURE #86: BEST-FIT AUTO TABLE ALLOCATION ALGORITHM
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public RestaurantTable findBestFitTable(TableType tableType, Integer guestCount) {

        if (guestCount == null || guestCount <= 0) {
            throw new IllegalArgumentException("Guest count must be at least 1 person");
        }

        TableType requestedType = tableType != null ? tableType : TableType.STANDARD;

        // 1. Primary search: Exact tableType match + capacity >= guests + status AVAILABLE
        List<RestaurantTable> candidates = tableRepository.findByActiveTrue().stream()
                .filter(t -> t.getStatus() == TableStatus.AVAILABLE)
                .filter(t -> t.getTableType() == requestedType)
                .filter(t -> t.getCapacity() >= guestCount)
                .sorted(Comparator.comparingInt(RestaurantTable::getCapacity)
                        .thenComparing(RestaurantTable::getTableNumber))
                .collect(Collectors.toList());

        // 2. Fallback search: If preferred type unavailable, fallback to STANDARD (if requestedType was not STANDARD)
        if (candidates.isEmpty() && requestedType != TableType.STANDARD) {
            candidates = tableRepository.findByActiveTrue().stream()
                    .filter(t -> t.getStatus() == TableStatus.AVAILABLE)
                    .filter(t -> t.getTableType() == TableType.STANDARD)
                    .filter(t -> t.getCapacity() >= guestCount)
                    .sorted(Comparator.comparingInt(RestaurantTable::getCapacity)
                            .thenComparing(RestaurantTable::getTableNumber))
                    .collect(Collectors.toList());
        }

        if (candidates.isEmpty()) {
            throw new ResourceNotFoundException(
                    "No available table found with sufficient capacity (" + guestCount + " guests) for type: " + requestedType);
        }

        return candidates.get(0);
    }

    @Override
    @Transactional(readOnly = true)
    public RestaurantTableResponse previewAutoAllocation(TableType tableType, Integer guestCount) {
        RestaurantTable bestFit = findBestFitTable(tableType, guestCount);
        return mapToResponse(bestFit);
    }

    // =========================================================================
    // FEATURE #87: SEAT CAPACITY VALIDATION
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public boolean validateTableCapacity(Long tableId, Integer guestCount) {

        if (guestCount == null || guestCount <= 0) {
            throw new IllegalArgumentException("Guest count must be at least 1 person");
        }

        RestaurantTable table = tableRepository.findById(tableId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant table not found with ID: " + tableId));

        if (guestCount > table.getCapacity()) {
            throw new IllegalArgumentException(
                    "Guest count (" + guestCount + ") exceeds table capacity (" + table.getCapacity() + " seats)");
        }

        return true;
    }

    // =========================================================================
    // FEATURE #101: VIP TABLES
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public List<RestaurantTableResponse> getVipTables(Boolean availableOnly, Integer minCapacity) {

        boolean filterAvailable = Boolean.TRUE.equals(availableOnly);

        return tableRepository.findByActiveTrue().stream()
                .filter(t -> t.getTableType() == TableType.VIP)
                .filter(t -> !filterAvailable || t.getStatus() == TableStatus.AVAILABLE)
                .filter(t -> minCapacity == null || t.getCapacity() >= minCapacity)
                .sorted(Comparator.comparingInt(RestaurantTable::getCapacity)
                        .thenComparing(RestaurantTable::getTableNumber))
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // =========================================================================
    // FEATURE #102: OUTDOOR TABLES
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public List<RestaurantTableResponse> getOutdoorTables(Boolean availableOnly, Integer minCapacity) {

        boolean filterAvailable = Boolean.TRUE.equals(availableOnly);

        return tableRepository.findByActiveTrue().stream()
                .filter(t -> t.getTableType() == TableType.OUTDOOR)
                .filter(t -> !filterAvailable || t.getStatus() == TableStatus.AVAILABLE)
                .filter(t -> minCapacity == null || t.getCapacity() >= minCapacity)
                .sorted(Comparator.comparingInt(RestaurantTable::getCapacity)
                        .thenComparing(RestaurantTable::getTableNumber))
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private RestaurantTableResponse mapToResponse(RestaurantTable table) {
        return RestaurantTableResponse.builder()
                .id(table.getId())
                .tableNumber(table.getTableNumber())
                .capacity(table.getCapacity())
                .tableType(table.getTableType())
                .status(table.getStatus())
                .locationDescription(table.getLocationDescription())
                .active(table.getActive())
                .createdAt(table.getCreatedAt())
                .updatedAt(table.getUpdatedAt())
                .build();
    }
}