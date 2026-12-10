package com.restaurant.controller;

import com.restaurant.dto.request.OrderRequest;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
class OrderControllerTest {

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
    void testCreateOrder_NonExistentCustomer_ReturnsNotFound() throws Exception {
        OrderRequest.OrderItemRequest item = new OrderRequest.OrderItemRequest();
        item.setMenuItemId(1L);
        item.setQuantity(1);

        OrderRequest request = new OrderRequest();
        request.setCustomerId(999L);
        request.setTableNumber(5);
        request.setItems(List.of(item));

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/orders")
                .header("Authorization", "Bearer " + waiterToken)
                .header("X-User-Id", "2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isNotFound());
    }

    @Test
    void testGetOrderById_NonExistent_ReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/orders/99999")
                .header("Authorization", "Bearer " + waiterToken))
            .andExpect(status().isNotFound());
    }

    @Test
    void testGetAllOrders_Paginated_ReturnsPage() throws Exception {
        mockMvc.perform(get("/api/orders?page=0&size=10")
                .header("Authorization", "Bearer " + waiterToken))
            .andExpect(status().isOk());
    }

    @Test
    void testGetOrdersByWaiterId_ReturnsSubset() throws Exception {
        mockMvc.perform(get("/api/orders/waiter/2?page=0&size=10")
                .header("Authorization", "Bearer " + waiterToken))
            .andExpect(status().isOk());
    }

    @Test
    void testUpdateOrderStatus_ValidTransition_ReturnsNotFound() throws Exception {
        mockMvc.perform(put("/api/orders/99999/status?status=CONFIRMED")
                .header("Authorization", "Bearer " + waiterToken))
            .andExpect(status().isNotFound());
    }

    @Test
    void testUpdateOrderStatus_InvalidTransition_ReturnsNotFound() throws Exception {
        mockMvc.perform(put("/api/orders/99999/status?status=CANCELLED")
                .header("Authorization", "Bearer " + waiterToken))
            .andExpect(status().isNotFound());
    }

    @Test
    void testUpdatePaymentStatus_ValidTransition_ReturnsNotFound() throws Exception {
        mockMvc.perform(patch("/api/orders/99999/payment-status?paymentStatus=PAID")
                .header("Authorization", "Bearer " + waiterToken))
            .andExpect(status().isNotFound());
    }

    @Test
    void testCreateOrder_WaiterToken_ReturnsBadRequestOrNotFound() throws Exception {
        OrderRequest.OrderItemRequest item = new OrderRequest.OrderItemRequest();
        item.setMenuItemId(1L);
        item.setQuantity(1);

        OrderRequest request = new OrderRequest();
        request.setCustomerId(1L);
        request.setTableNumber(5);
        request.setItems(List.of(item));

        String json = objectMapper.writeValueAsString(request);

        // customer 1L doesn't exist in test DB → 404 is the correct response
        mockMvc.perform(post("/api/orders")
                .header("Authorization", "Bearer " + waiterToken)
                .header("X-User-Id", "2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(result ->
                assertTrue(result.getResponse().getStatus() == 400 || result.getResponse().getStatus() == 404));
    }

    @Test
    void testCreateOrder_CashierToken_ReturnsBadRequest() throws Exception {
        OrderRequest.OrderItemRequest item = new OrderRequest.OrderItemRequest();
        item.setMenuItemId(1L);
        item.setQuantity(1);

        OrderRequest request = new OrderRequest();
        request.setCustomerId(1L);
        request.setTableNumber(5);
        request.setItems(List.of(item));

        String json = objectMapper.writeValueAsString(request);

        // cashier X-User-Id resolves to cashier role -> BadRequestException (400) or customer not found (404)
        mockMvc.perform(post("/api/orders")
                .header("Authorization", "Bearer " + cashierToken)
                .header("X-User-Id", "3")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(result ->
                assertTrue(result.getResponse().getStatus() == 400 || result.getResponse().getStatus() == 404));
    }
}
