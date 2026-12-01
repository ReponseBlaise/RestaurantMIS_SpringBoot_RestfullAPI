package com.restaurant.dto.request;

import com.restaurant.model.StockMovement;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class StockMovementRequest {

    @NotNull
    private Long inventoryItemId;

    @NotNull
    private StockMovement.MovementType movementType;

    @NotNull
    private StockMovement.MovementReason movementReason;

    @Positive
    private Integer quantity;

    private BigDecimal unitCost;

    private String notes;
}
