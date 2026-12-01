package com.restaurant.dto.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
public class CostProfitDto {

    private BigDecimal totalStockInCost;
    private BigDecimal totalStockOutCost;
    private BigDecimal totalSalesRevenue;
    private BigDecimal grossProfit;
    private BigDecimal grossProfitMargin;
    private Long totalItemsSold;
    private Long totalStockMovements;
}
