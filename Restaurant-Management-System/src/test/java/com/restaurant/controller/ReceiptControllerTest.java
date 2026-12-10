package com.restaurant.controller;

import com.restaurant.model.User;
import com.restaurant.repository.UserRepository;
import com.restaurant.security.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
class ReceiptControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    private String managerToken;
    private String waiterToken;
    private String cashierToken;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
            .apply(SecurityMockMvcConfigurers.springSecurity())
            .build();
        userRepository.deleteAll();

        User manager = User.builder()
            .username("manager_test")
            .password(passwordEncoder.encode("pass123"))
            .fullName("Test Manager")
            .role(User.UserRole.MANAGER)
            .phone("+250788000001")
            .email("manager@test.com")
            .isActive(true)
            .build();
        userRepository.save(manager);

        User waiter = User.builder()
            .username("waiter_test")
            .password(passwordEncoder.encode("pass123"))
            .fullName("Test Waiter")
            .role(User.UserRole.WAITER)
            .phone("+250788000002")
            .email("waiter@test.com")
            .isActive(true)
            .build();
        userRepository.save(waiter);

        User cashier = User.builder()
            .username("cashier_test")
            .password(passwordEncoder.encode("pass123"))
            .fullName("Test Cashier")
            .role(User.UserRole.CASHIER)
            .phone("+250788000003")
            .email("cashier@test.com")
            .isActive(true)
            .build();
        userRepository.save(cashier);

        managerToken = jwtUtil.generateToken("manager_test", "MANAGER");
        waiterToken = jwtUtil.generateToken("waiter_test", "WAITER");
        cashierToken = jwtUtil.generateToken("cashier_test", "CASHIER");
    }

    @Test
    void testGenerateReceipt_NonExistentOrder_ReturnsNotFound() throws Exception {
        mockMvc.perform(post("/api/receipts/order/99999")
                .header("Authorization", "Bearer " + cashierToken)
                .header("X-User-Id", "3"))
            .andExpect(status().isNotFound());
    }

    @Test
    void testGetReceiptByOrderId_NonExistent_ReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/receipts/order/99999")
                .header("Authorization", "Bearer " + cashierToken))
            .andExpect(status().isNotFound());
    }

    @Test
    void testDownloadReceipt_NonExistent_ReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/receipts/99999/download")
                .header("Authorization", "Bearer " + cashierToken))
            .andExpect(status().isNotFound());
    }

    @Test
    void testDashboardAccess_AllRoles_ReturnsOk() throws Exception {
        mockMvc.perform(get("/api/dashboard")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/dashboard")
                .header("Authorization", "Bearer " + waiterToken))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/dashboard")
                .header("Authorization", "Bearer " + cashierToken))
            .andExpect(status().isOk());
    }

    @Test
    void testEmployeeAnalytics_ManagerToken_ReturnsOk() throws Exception {
        mockMvc.perform(get("/api/employees")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk());
    }

    @Test
    void testEmployeeAnalytics_WaiterToken_ReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/employees")
                .header("Authorization", "Bearer " + waiterToken))
            .andExpect(status().isForbidden());
    }

    @Test
    void testGenerateReceipt_WaiterToken_ReturnsNotFound() throws Exception {
        // Waiter role is blocked at security layer (403) before reaching service
        mockMvc.perform(post("/api/receipts/order/99999")
                .header("Authorization", "Bearer " + waiterToken)
                .header("X-User-Id", "2"))
            .andExpect(status().isForbidden());
    }
}
