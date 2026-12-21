package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.godavariskitchen.enums.TableStatus;
import com.godavariskitchen.enums.TableType;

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
public class RestaurantTableResponse {

    private Long id;
    private String tableNumber;
    private Integer capacity;
    private TableType tableType;
    private TableStatus status;
    private String locationDescription;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}