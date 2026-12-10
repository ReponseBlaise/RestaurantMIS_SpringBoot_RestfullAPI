package com.restaurant.controller;

import com.restaurant.dto.request.CustomerRequest;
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
class CustomerControllerTest {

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
    void testCreateCustomer_ValidPayload_ReturnsCreated() throws Exception {
        CustomerRequest request = new CustomerRequest();
        request.setName("Patrick Habimana");
        request.setPhone("+250788000001");
        request.setEmail("patrick@test.com");

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/customers")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated());
    }

    @Test
    void testCreateCustomer_DuplicatePhone_ReturnsBadRequest() throws Exception {
        CustomerRequest request1 = new CustomerRequest();
        request1.setName("Customer 1");
        request1.setPhone("+25078800001");
        request1.setEmail("cust1@test.com");

        CustomerRequest request2 = new CustomerRequest();
        request2.setName("Customer 2");
        request2.setPhone("+25078800001");
        request2.setEmail("cust2@test.com");

        String json1 = objectMapper.writeValueAsString(request1);
        String json2 = objectMapper.writeValueAsString(request2);

        mockMvc.perform(post("/api/customers")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json1))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/customers")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json2))
            .andExpect(status().isBadRequest());
    }

    @Test
    void testGetCustomerById_ValidId_ReturnsOk() throws Exception {
        CustomerRequest request = new CustomerRequest();
        request.setName("Test Customer");
        request.setPhone("+25078800005");
        request.setEmail("customer@test.com");

        String json = objectMapper.writeValueAsString(request);

        var result = mockMvc.perform(post("/api/customers")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated())
            .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        com.fasterxml.jackson.databind.JsonNode node = objectMapper.readTree(responseBody);
        Long customerId = node.path("data").path("id").asLong();

        mockMvc.perform(get("/api/customers/" + customerId)
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk());
    }

    @Test
    void testGetCustomersByProvince_Kigali_ReturnsKigaliCustomers() throws Exception {
        mockMvc.perform(get("/api/customers/province/Kigali")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk());
    }

    @Test
    void testGetCustomersByProvincePaginated_ReturnsPage() throws Exception {
        mockMvc.perform(get("/api/customers/province/Kigali/paginated?page=0&size=10")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk());
    }

    @Test
    void testGetCustomersByDistrict_ReturnsOk() throws Exception {
        mockMvc.perform(get("/api/customers/district/Nyarugenge?page=0&size=10")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk());
    }

    @Test
    void testUpdateCustomer_ValidPayload_ReturnsOk() throws Exception {
        CustomerRequest request = new CustomerRequest();
        request.setName("Original Name");
        request.setPhone("+250788000010");
        request.setEmail("original@test.com");

        String json = objectMapper.writeValueAsString(request);

        var result = mockMvc.perform(post("/api/customers")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated())
            .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        com.fasterxml.jackson.databind.JsonNode node = objectMapper.readTree(responseBody);
        Long customerId = node.path("data").path("id").asLong();

        CustomerRequest updateRequest = new CustomerRequest();
        updateRequest.setName("Updated Name");
        updateRequest.setPhone("+250788000010");
        updateRequest.setEmail("updated@test.com");

        String updateJson = objectMapper.writeValueAsString(updateRequest);

        mockMvc.perform(put("/api/customers/" + customerId)
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateJson))
            .andExpect(status().isOk());
    }

    @Test
    void testDeleteCustomer_ValidId_ReturnsNoContent() throws Exception {
        CustomerRequest request = new CustomerRequest();
        request.setName("To Delete");
        request.setPhone("+250788000011");
        request.setEmail("todelete@test.com");

        String json = objectMapper.writeValueAsString(request);

        var result = mockMvc.perform(post("/api/customers")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated())
            .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        com.fasterxml.jackson.databind.JsonNode node = objectMapper.readTree(responseBody);
        Long customerId = node.path("data").path("id").asLong();

        mockMvc.perform(delete("/api/customers/" + customerId)
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isNoContent());
    }

    @Test
    void testDeleteCustomer_NonExistentId_ReturnsNotFound() throws Exception {
        mockMvc.perform(delete("/api/customers/99999")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isNotFound());
    }

    @Test
    void testCreateCustomer_CashierToken_ReturnsForbidden() throws Exception {
        CustomerRequest request = new CustomerRequest();
        request.setName("Cashier Customer");
        request.setPhone("+250788000020");
        request.setEmail("cashier@test.com");

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/customers")
                .header("Authorization", "Bearer " + cashierToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isForbidden());
    }
}
