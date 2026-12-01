package com.restaurant.dto.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class InventoryTrendDto {

    private LocalDateTime date;
    private Integer stockIn;
    private Integer stockOut;
    private Integer netChange;
    private BigDecimal stockInCost;
    private BigDecimal stockOutValue;
}
