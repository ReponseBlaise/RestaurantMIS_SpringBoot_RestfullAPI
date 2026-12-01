package com.restaurant.repository;

import com.restaurant.model.InventoryItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InventoryRepository extends JpaRepository<InventoryItem, Long> {

    Optional<InventoryItem> findByMenuItemId(Long menuItemId);

    @Query("SELECT i FROM InventoryItem i WHERE i.currentStock <= i.reorderLevel")
    Page<InventoryItem> findLowStock(Pageable pageable);

    @Query("SELECT i FROM InventoryItem i JOIN i.menuItem m WHERE m.name ILIKE %:search%")
    Page<InventoryItem> searchByMenuItemName(@Param("search") String search, Pageable pageable);

    @Query("SELECT COUNT(i) FROM InventoryItem i WHERE i.currentStock <= i.reorderLevel")
    Long countLowStock();
}
