package com.restaurant.service;

import com.restaurant.dto.response.EmployeeAnalysisDto;
import com.restaurant.model.Order;
import com.restaurant.model.Receipt;
import com.restaurant.model.User;
import com.restaurant.repository.OrderRepository;
import com.restaurant.repository.ReceiptRepository;
import com.restaurant.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EmployeeAnalysisService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final ReceiptRepository receiptRepository;

    @Transactional(readOnly = true)
    public List<EmployeeAnalysisDto> analyzeAllEmployees() {
        List<User> employees = userRepository.findAll();
        return employees.stream()
            .map(this::analyzeEmployee)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EmployeeAnalysisDto analyzeEmployee(Long employeeId) {
        User employee = userRepository.findById(employeeId)
            .orElseThrow(() -> new RuntimeException("Employee not found"));
        return analyzeEmployee(employee);
    }

    private EmployeeAnalysisDto analyzeEmployee(User employee) {
        Long totalOrders = orderRepository.countByWaiterId(employee.getId());
        Long totalReceipts = receiptRepository.countByGeneratedById(employee.getId());
        BigDecimal totalRevenue = orderRepository.sumRevenueByWaiterId(employee.getId());
        Long pendingOrders = orderRepository.countByWaiterIdAndStatus(employee.getId(), Order.OrderStatus.PENDING);

        return EmployeeAnalysisDto.builder()
            .id(employee.getId())
            .username(employee.getUsername())
            .fullName(employee.getFullName())
            .role(employee.getRole().name())
            .isActive(employee.getIsActive())
            .totalOrdersHandled(totalOrders != null ? totalOrders : 0L)
            .totalReceiptsGenerated(totalReceipts != null ? totalReceipts : 0L)
            .totalRevenueGenerated(totalRevenue != null ? totalRevenue : BigDecimal.ZERO)
            .pendingOrders(pendingOrders != null ? pendingOrders : 0L)
            .createdAt(employee.getCreatedAt())
            .build();
    }

    @Transactional(readOnly = true)
    public Page<User> getEmployeesByRole(String role, Pageable pageable) {
        User.UserRole userRole = User.UserRole.valueOf(role.toUpperCase());
        return userRepository.findByRole(userRole, pageable);
    }
}
