package com.restaurant.dto.response;

import com.restaurant.model.StockMovement;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class StockMovementResponse {

    private Long id;
    private Long inventoryItemId;
    private String menuItemName;
    private StockMovement.MovementType movementType;
    private StockMovement.MovementReason movementReason;
    private Integer quantity;
    private BigDecimal unitCost;
    private BigDecimal totalCost;
    private String notes;
    private LocalDateTime createdAt;

    public static StockMovementResponse fromEntity(StockMovement movement) {
        return StockMovementResponse.builder()
            .id(movement.getId())
            .inventoryItemId(movement.getInventoryItem() != null ? movement.getInventoryItem().getId() : null)
            .menuItemName(movement.getInventoryItem() != null && movement.getInventoryItem().getMenuItem() != null
                ? movement.getInventoryItem().getMenuItem().getName() : "Unknown")
            .movementType(movement.getMovementType())
            .movementReason(movement.getMovementReason())
            .quantity(movement.getQuantity())
            .unitCost(movement.getUnitCost())
            .totalCost(movement.getTotalCost())
            .notes(movement.getNotes())
            .createdAt(movement.getCreatedAt())
            .build();
    }
}
