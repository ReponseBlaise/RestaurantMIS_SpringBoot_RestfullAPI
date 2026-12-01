package com.restaurant.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class InventoryItemRequest {

    @NotNull
    private Long menuItemId;

    @PositiveOrZero
    private Integer currentStock = 0;

    @NotNull
    private BigDecimal unitCost;

    private Integer reorderLevel = 10;

    private Integer reorderQuantity = 50;
}
