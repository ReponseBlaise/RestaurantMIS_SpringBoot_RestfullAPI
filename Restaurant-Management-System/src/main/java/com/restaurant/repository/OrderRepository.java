package com.restaurant.repository;

import com.restaurant.model.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    Page<Order> findByWaiterId(Long waiterId, Pageable pageable);
    
    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.orderItems oi LEFT JOIN FETCH oi.menuItem WHERE o.waiter.id = :waiterId")
    Page<Order> findByWaiterIdWithItems(@Param("waiterId") Long waiterId, Pageable pageable);
    
    Page<Order> findByCustomerId(Long customerId, Pageable pageable);
    
    Page<Order> findByStatus(Order.OrderStatus status, Pageable pageable);
    
    Page<Order> findByPaymentStatus(Order.PaymentStatus paymentStatus, Pageable pageable);
    
    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.orderItems oi LEFT JOIN FETCH oi.menuItem")
    Page<Order> findAllWithItems(Pageable pageable);
    
    boolean existsByOrderNumber(String orderNumber);
    
    Long countByStatus(Order.OrderStatus status);
    
    Long countByWaiterId(Long waiterId);
    
    Long countByWaiterIdAndStatus(Long waiterId, Order.OrderStatus status);
    
    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.waiter.id = :waiterId AND o.paymentStatus = com.restaurant.model.Order.PaymentStatus.PAID")
    BigDecimal sumRevenueByWaiterId(@Param("waiterId") Long waiterId);
    
    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.paymentStatus = com.restaurant.model.Order.PaymentStatus.PAID")
    BigDecimal sumTotalRevenue();

    Page<Order> findByPaymentStatusAndOrderDateBetween(com.restaurant.model.Order.PaymentStatus paymentStatus, LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);
}
