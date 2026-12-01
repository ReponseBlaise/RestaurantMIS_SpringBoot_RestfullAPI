package com.restaurant.dto.response;

import com.restaurant.model.InventoryItem;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class InventoryItemResponse {

    private Long id;
    private Long menuItemId;
    private String menuItemName;
    private String category;
    private BigDecimal sellingPrice;
    private Integer currentStock;
    private BigDecimal unitCost;
    private BigDecimal totalStockValue;
    private Integer reorderLevel;
    private Integer reorderQuantity;
    private Boolean isLowStock;
    private LocalDateTime lastRestocked;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static InventoryItemResponse fromEntity(InventoryItem item) {
        BigDecimal sellingPrice = item.getMenuItem() != null ? item.getMenuItem().getPrice() : BigDecimal.ZERO;
        Integer stock = item.getCurrentStock() != null ? item.getCurrentStock() : 0;
        BigDecimal unitCost = item.getUnitCost() != null ? item.getUnitCost() : BigDecimal.ZERO;

        return InventoryItemResponse.builder()
            .id(item.getId())
            .menuItemId(item.getMenuItem() != null ? item.getMenuItem().getId() : null)
            .menuItemName(item.getMenuItem() != null ? item.getMenuItem().getName() : "Unknown")
            .category(item.getMenuItem() != null ? item.getMenuItem().getCategory() : "Unknown")
            .sellingPrice(sellingPrice)
            .currentStock(stock)
            .unitCost(unitCost)
            .totalStockValue(unitCost.multiply(BigDecimal.valueOf(stock)))
            .reorderLevel(item.getReorderLevel() != null ? item.getReorderLevel() : 0)
            .reorderQuantity(item.getReorderQuantity() != null ? item.getReorderQuantity() : 0)
            .isLowStock(stock <= (item.getReorderLevel() != null ? item.getReorderLevel() : 0))
            .lastRestocked(item.getLastRestocked())
            .createdAt(item.getCreatedAt())
            .updatedAt(item.getUpdatedAt())
            .build();
    }
}
