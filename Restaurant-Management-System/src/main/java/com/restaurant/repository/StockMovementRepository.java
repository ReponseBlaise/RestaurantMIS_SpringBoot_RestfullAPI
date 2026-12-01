package com.restaurant.repository;

import com.restaurant.model.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
@Repository
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    Page<StockMovement> findByInventoryItemId(Long inventoryItemId, Pageable pageable);

    Page<StockMovement> findByMovementType(StockMovement.MovementType movementType, Pageable pageable);

    Page<StockMovement> findByMovementReason(StockMovement.MovementReason movementReason, Pageable pageable);

    Page<StockMovement> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end, Pageable pageable);

    @Query("SELECT m FROM StockMovement m WHERE m.createdAt BETWEEN :start AND :end ORDER BY m.createdAt ASC")
    List<StockMovement> findMovementsByDateRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COALESCE(SUM(m.totalCost), 0) FROM StockMovement m WHERE m.movementType = com.restaurant.model.StockMovement.MovementType.STOCK_IN AND m.createdAt BETWEEN :start AND :end")
    BigDecimal sumStockInCost(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COALESCE(SUM(m.totalCost), 0) FROM StockMovement m WHERE m.movementType = com.restaurant.model.StockMovement.MovementType.STOCK_OUT AND m.createdAt BETWEEN :start AND :end")
    BigDecimal sumStockOutCost(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT m.inventoryItem.id, m.inventoryItem.menuItem.name, SUM(m.quantity) FROM StockMovement m WHERE m.movementType = com.restaurant.model.StockMovement.MovementType.STOCK_OUT AND m.createdAt BETWEEN :start AND :end GROUP BY m.inventoryItem.id, m.inventoryItem.menuItem.name ORDER BY SUM(m.quantity) DESC")
    List<Object[]> topSellingItems(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    Long countByCreatedAtBetween(LocalDateTime startDate, LocalDateTime endDate);
}
