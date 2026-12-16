package com.restaurant.repository;

import com.restaurant.model.Receipt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface ReceiptRepository extends JpaRepository<Receipt, Long> {
    Optional<Receipt> findByOrderId(Long orderId);
    
    boolean existsByOrderId(Long orderId);
    
    boolean existsByReceiptNumber(String receiptNumber);
    
    Long countByGeneratedById(Long generatedById);

    @Query("SELECT COALESCE(SUM(r.totalAmount), 0) FROM Receipt r WHERE r.generatedBy.id = :generatedById")
    BigDecimal sumTotalRevenueByGeneratedById(@Param("generatedById") Long generatedById);
}
