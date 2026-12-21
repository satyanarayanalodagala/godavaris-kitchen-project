package com.godavariskitchen.service;

import com.godavariskitchen.dto.response.CustomerDashboardResponse;

public interface CustomerDashboardService {

    CustomerDashboardResponse getCustomerDashboard(String email);

}