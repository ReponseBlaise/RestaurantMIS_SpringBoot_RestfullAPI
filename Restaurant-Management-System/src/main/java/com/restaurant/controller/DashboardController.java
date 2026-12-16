package com.restaurant.controller;

import com.restaurant.dto.response.ApiResponse;
import com.restaurant.dto.response.DashboardResponse;
import com.restaurant.model.Order;
import com.restaurant.model.User;
import com.restaurant.repository.CustomerRepository;
import com.restaurant.repository.MenuItemRepository;
import com.restaurant.repository.OrderRepository;
import com.restaurant.repository.ReceiptRepository;
import com.restaurant.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final MenuItemRepository menuItemRepository;
    private final OrderRepository orderRepository;
    private final ReceiptRepository receiptRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<DashboardResponse>> getStats(
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId,
            @RequestParam(value = "userId", required = false) Long paramUserId) {
        DashboardResponse stats = new DashboardResponse();

        Long userId = paramUserId != null ? paramUserId : headerUserId;
        User user = userId != null ? userRepository.findById(userId).orElse(null) : null;
        User.UserRole role = user != null ? user.getRole() : null;

        if (role == User.UserRole.MANAGER) {
            stats.setTotalUsers(userRepository.count());
            stats.setTotalCustomers(customerRepository.count());
            stats.setTotalMenuItems(menuItemRepository.count());
            stats.setTotalOrders(orderRepository.count());
            stats.setPendingOrders(orderRepository.countByStatus(Order.OrderStatus.PENDING));
            stats.setTotalRevenue(orderRepository.sumTotalRevenue());
        } else if (role == User.UserRole.WAITER) {
            stats.setTotalUsers(0L);
            stats.setTotalCustomers(0L);
            stats.setTotalMenuItems(0L);
            stats.setTotalOrders(orderRepository.countByWaiterId(userId));
            stats.setPendingOrders(orderRepository.countByWaiterIdAndStatus(userId, Order.OrderStatus.PENDING));
            stats.setTotalRevenue(orderRepository.sumRevenueByWaiterId(userId));
        } else if (role == User.UserRole.CASHIER) {
            stats.setTotalUsers(0L);
            stats.setTotalCustomers(0L);
            stats.setTotalMenuItems(0L);
            stats.setTotalOrders(receiptRepository.countByGeneratedById(userId));
            stats.setPendingOrders(0L);
            stats.setTotalRevenue(receiptRepository.sumTotalRevenueByGeneratedById(userId));
        } else {
            stats.setTotalUsers(0L);
            stats.setTotalCustomers(0L);
            stats.setTotalMenuItems(0L);
            stats.setTotalOrders(0L);
            stats.setPendingOrders(0L);
            stats.setTotalRevenue(BigDecimal.ZERO);
        }

        return ResponseEntity.ok(ApiResponse.success("Dashboard stats", stats));
    }
}
