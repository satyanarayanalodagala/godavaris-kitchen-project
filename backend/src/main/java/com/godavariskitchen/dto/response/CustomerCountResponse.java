package com.godavariskitchen.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerCountResponse {
    private long totalRegisteredCustomers;
    private long activeCustomers;
    private long emailVerifiedCustomers;
    private long newCustomersToday;
    private long newCustomersThisMonth;
    private long repeatCustomers;
}