package com.restaurant.dto.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class EmployeeAnalysisDto {
    private Long id;
    private String username;
    private String fullName;
    private String role;
    private Boolean isActive;
    private Long totalOrdersHandled;
    private Long totalReceiptsGenerated;
    private BigDecimal totalRevenueGenerated;
    private Long pendingOrders;
    private LocalDateTime createdAt;
}
