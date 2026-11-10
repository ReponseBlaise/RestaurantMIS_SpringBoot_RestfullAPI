package com.restaurant.controller;

import com.restaurant.dto.response.ApiResponse;
import com.restaurant.dto.response.DashboardResponse;
import com.restaurant.model.Order;
import com.restaurant.repository.CustomerRepository;
import com.restaurant.repository.MenuItemRepository;
import com.restaurant.repository.OrderRepository;
import com.restaurant.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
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

    @GetMapping
    public ResponseEntity<ApiResponse<DashboardResponse>> getStats(@AuthenticationPrincipal UserDetails userDetails) {
        DashboardResponse stats = new DashboardResponse();
        stats.setTotalUsers(userRepository.count());
        stats.setTotalCustomers(customerRepository.count());
        stats.setTotalMenuItems(menuItemRepository.count());
        stats.setTotalOrders(orderRepository.count());
        stats.setPendingOrders(orderRepository.countByStatus(Order.OrderStatus.PENDING));
        stats.setTotalRevenue(orderRepository.sumTotalRevenue());
        return ResponseEntity.ok(ApiResponse.success("Dashboard stats", stats));
    }
}
