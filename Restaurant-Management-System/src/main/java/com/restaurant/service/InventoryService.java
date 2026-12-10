package com.restaurant.service;

import com.restaurant.dto.request.InventoryItemRequest;
import com.restaurant.dto.request.StockMovementRequest;
import com.restaurant.dto.response.CostProfitDto;
import com.restaurant.dto.response.InventoryItemResponse;
import com.restaurant.dto.response.InventoryTrendDto;
import com.restaurant.dto.response.StockMovementResponse;
import com.restaurant.exception.BadRequestException;
import com.restaurant.exception.ResourceNotFoundException;
import com.restaurant.model.InventoryItem;
import com.restaurant.model.MenuItem;
import com.restaurant.model.Order;
import com.restaurant.model.OrderItem;
import com.restaurant.model.StockMovement;
import com.restaurant.repository.InventoryRepository;
import com.restaurant.repository.MenuItemRepository;
import com.restaurant.repository.OrderItemRepository;
import com.restaurant.repository.OrderRepository;
import com.restaurant.repository.StockMovementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final StockMovementRepository stockMovementRepository;
    private final MenuItemRepository menuItemRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    @Transactional
    public InventoryItemResponse createInventoryItem(InventoryItemRequest request) {
        MenuItem menuItem = menuItemRepository.findById(request.getMenuItemId())
            .orElseThrow(() -> new ResourceNotFoundException("Menu item not found"));

        if (inventoryRepository.findByMenuItemId(request.getMenuItemId()).isPresent()) {
            throw new BadRequestException("Inventory item already exists for this menu item");
        }

        InventoryItem inventoryItem = InventoryItem.builder()
            .menuItem(menuItem)
            .currentStock(request.getCurrentStock() != null ? request.getCurrentStock() : 0)
            .unitCost(request.getUnitCost() != null ? request.getUnitCost() : BigDecimal.ZERO)
            .reorderLevel(request.getReorderLevel() != null ? request.getReorderLevel() : 10)
            .reorderQuantity(request.getReorderQuantity() != null ? request.getReorderQuantity() : 50)
            .build();

        inventoryItem = inventoryRepository.save(inventoryItem);
        return InventoryItemResponse.fromEntity(inventoryItem);
    }

    public InventoryItemResponse getInventoryItemById(Long id) {
        InventoryItem item = inventoryRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Inventory item not found"));
        return InventoryItemResponse.fromEntity(item);
    }

    public Page<InventoryItemResponse> getAllInventoryItems(Pageable pageable) {
        Page<InventoryItem> items = inventoryRepository.findAll(pageable);
        return items.map(InventoryItemResponse::fromEntity);
    }

    public Page<InventoryItemResponse> getLowStockItems(Pageable pageable) {
        Page<InventoryItem> items = inventoryRepository.findLowStock(pageable);
        return items.map(InventoryItemResponse::fromEntity);
    }

    @Transactional
    public InventoryItemResponse updateInventoryItem(Long id, InventoryItemRequest request) {
        InventoryItem item = inventoryRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Inventory item not found"));

        MenuItem menuItem = menuItemRepository.findById(request.getMenuItemId())
            .orElseThrow(() -> new ResourceNotFoundException("Menu item not found"));

        item.setMenuItem(menuItem);
        item.setCurrentStock(request.getCurrentStock() != null ? request.getCurrentStock() : item.getCurrentStock());
        item.setUnitCost(request.getUnitCost() != null ? request.getUnitCost() : item.getUnitCost());
        item.setReorderLevel(request.getReorderLevel() != null ? request.getReorderLevel() : item.getReorderLevel());
        item.setReorderQuantity(request.getReorderQuantity() != null ? request.getReorderQuantity() : item.getReorderQuantity());
        item.setUpdatedAt(LocalDateTime.now());

        item = inventoryRepository.save(item);
        return InventoryItemResponse.fromEntity(item);
    }

    @Transactional
    public StockMovementResponse recordStockMovement(StockMovementRequest request) {
        InventoryItem inventoryItem = inventoryRepository.findById(request.getInventoryItemId())
            .orElseThrow(() -> new ResourceNotFoundException("Inventory item not found"));

        BigDecimal unitCost = request.getUnitCost() != null ? request.getUnitCost() : inventoryItem.getUnitCost();
        BigDecimal totalCost = unitCost.multiply(BigDecimal.valueOf(request.getQuantity()));

        StockMovement movement = StockMovement.builder()
            .inventoryItem(inventoryItem)
            .movementType(request.getMovementType())
            .movementReason(request.getMovementReason())
            .quantity(request.getQuantity())
            .unitCost(unitCost)
            .totalCost(totalCost)
            .notes(request.getNotes())
            .build();

        movement = stockMovementRepository.save(movement);

        // Update inventory stock
        Integer currentStock = inventoryItem.getCurrentStock() != null ? inventoryItem.getCurrentStock() : 0;
        Integer newStock;
        switch (request.getMovementType()) {
            case STOCK_IN:
                newStock = currentStock + request.getQuantity();
                inventoryItem.setLastRestocked(LocalDateTime.now());
                break;
            case STOCK_OUT:
                if (currentStock < request.getQuantity()) {
                    throw new BadRequestException("Insufficient stock. Current stock: " + currentStock);
                }
                newStock = currentStock - request.getQuantity();
                break;
            case ADJUSTMENT:
                newStock = request.getQuantity();
                break;
            default:
                newStock = currentStock;
        }
        inventoryItem.setCurrentStock(newStock);
        inventoryItem.setUpdatedAt(LocalDateTime.now());
        inventoryRepository.save(inventoryItem);

        return StockMovementResponse.fromEntity(movement);
    }

    public Page<StockMovementResponse> getStockMovements(
            Long inventoryItemId,
            StockMovement.MovementType movementType,
            StockMovement.MovementReason movementReason,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable) {

        Page<StockMovement> movements;
        if (startDate != null && endDate != null) {
            movements = stockMovementRepository.findByCreatedAtBetween(startDate, endDate, pageable);
        } else if (inventoryItemId != null) {
            movements = stockMovementRepository.findByInventoryItemId(inventoryItemId, pageable);
        } else if (movementType != null) {
            movements = stockMovementRepository.findByMovementType(movementType, pageable);
        } else if (movementReason != null) {
            movements = stockMovementRepository.findByMovementReason(movementReason, pageable);
        } else {
            movements = stockMovementRepository.findAll(pageable);
        }
        return movements.map(StockMovementResponse::fromEntity);
    }

    public List<InventoryTrendDto> getStockTrends(LocalDateTime startDate, LocalDateTime endDate) {
        if (startDate == null) {
            startDate = LocalDateTime.now().minusDays(30);
        }
        if (endDate == null) {
            endDate = LocalDateTime.now();
        }

        List<StockMovement> movements = stockMovementRepository.findMovementsByDateRange(startDate, endDate);

        // Group by date
        java.util.Map<LocalDateTime, List<StockMovement>> byDate = movements.stream()
            .collect(Collectors.groupingBy(m -> m.getCreatedAt().toLocalDate().atStartOfDay()));

        List<InventoryTrendDto> trends = new ArrayList<>();
        byDate.forEach((date, dayMovements) -> {
            Integer stockIn = 0;
            Integer stockOut = 0;
            BigDecimal stockInCost = BigDecimal.ZERO;
            BigDecimal stockOutValue = BigDecimal.ZERO;

            for (StockMovement m : dayMovements) {
                if (m.getMovementType() == StockMovement.MovementType.STOCK_IN) {
                    stockIn += m.getQuantity();
                    stockInCost = stockInCost.add(m.getTotalCost() != null ? m.getTotalCost() : BigDecimal.ZERO);
                } else if (m.getMovementType() == StockMovement.MovementType.STOCK_OUT) {
                    stockOut += m.getQuantity();
                    stockOutValue = stockOutValue.add(m.getTotalCost() != null ? m.getTotalCost() : BigDecimal.ZERO);
                }
            }

            trends.add(InventoryTrendDto.builder()
                .date(date)
                .stockIn(stockIn)
                .stockOut(stockOut)
                .netChange(stockIn - stockOut)
                .stockInCost(stockInCost)
                .stockOutValue(stockOutValue)
                .build());
        });

        trends.sort((a, b) -> a.getDate().compareTo(b.getDate()));
        return trends;
    }

    public CostProfitDto getCostProfitAnalysis(LocalDateTime startDate, LocalDateTime endDate) {
        if (startDate == null) {
            startDate = LocalDateTime.now().minusDays(30);
        }
        if (endDate == null) {
            endDate = LocalDateTime.now();
        }
        // Set end date to end of day
        endDate = endDate.toLocalDate().atTime(LocalTime.MAX);

        BigDecimal stockInCost = stockMovementRepository.sumStockInCost(startDate, endDate);
        BigDecimal stockOutCost = stockMovementRepository.sumStockOutCost(startDate, endDate);

        // Get revenue from paid orders in the period
        List<Order> paidOrders = orderRepository.findByPaymentStatusAndOrderDateBetween(
            com.restaurant.model.Order.PaymentStatus.PAID, startDate, endDate,
            PageRequest.of(0, 1000)).getContent();
        BigDecimal totalSalesRevenue = paidOrders.stream()
            .map(Order::getTotalAmount)
            .filter(amount -> amount != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        Long totalItemsSold = orderItemRepository.countByOrderIn(paidOrders);

        BigDecimal grossProfit = totalSalesRevenue.subtract(stockOutCost != null ? stockOutCost : BigDecimal.ZERO);
        BigDecimal grossProfitMargin = totalSalesRevenue.compareTo(BigDecimal.ZERO) > 0
            ? grossProfit.divide(totalSalesRevenue, 4, BigDecimal.ROUND_HALF_UP).multiply(BigDecimal.valueOf(100))
            : BigDecimal.ZERO;

        Long totalMovements = stockMovementRepository.countByCreatedAtBetween(startDate, endDate);

        return CostProfitDto.builder()
            .totalStockInCost(stockInCost != null ? stockInCost : BigDecimal.ZERO)
            .totalStockOutCost(stockOutCost != null ? stockOutCost : BigDecimal.ZERO)
            .totalSalesRevenue(totalSalesRevenue)
            .grossProfit(grossProfit)
            .grossProfitMargin(grossProfitMargin)
            .totalItemsSold(totalItemsSold != null ? totalItemsSold : 0L)
            .totalStockMovements(totalMovements != null ? totalMovements : 0L)
            .build();
    }

    public Long getLowStockCount() {
        return inventoryRepository.countLowStock();
    }
}
