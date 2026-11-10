package com.restaurant.dto.response;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class DashboardResponse {
    private Long totalUsers;
    private Long totalCustomers;
    private Long totalMenuItems;
    private Long totalOrders;
    private Long pendingOrders;
    private BigDecimal totalRevenue;
}
