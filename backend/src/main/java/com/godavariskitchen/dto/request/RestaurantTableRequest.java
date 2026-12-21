package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.TableStatus;
import com.godavariskitchen.enums.TableType;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class RestaurantTableRequest {

    @NotBlank(message = "Table number is required")
    @Size(max = 50, message = "Table number cannot exceed 50 characters")
    private String tableNumber;

    @NotNull(message = "Seating capacity is required")
    @Min(value = 1, message = "Capacity must be at least 1 person")
    private Integer capacity;

    private TableType tableType;

    private TableStatus status;

    @Size(max = 255, message = "Location description cannot exceed 255 characters")
    private String locationDescription;

    public TableType getTableType() {
        return tableType;
    }

    public void setTableType(TableType tableType) {
        this.tableType = tableType;
    }
}