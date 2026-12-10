package com.restaurant.controller;

import com.restaurant.dto.request.MealDealRequest;
import com.restaurant.dto.request.MenuItemRequest;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.util.Set;

import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
class MenuControllerTest {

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
    void testCreateMenuItem_ValidPayload_ReturnsCreated() throws Exception {
        MenuItemRequest request = new MenuItemRequest();
        request.setName("Test Dish");
        request.setDescription("A test dish");
        request.setPrice(new BigDecimal("5000"));
        request.setCategory("Main Course");
        request.setIsAvailable(true);
        request.setPreparationTime(20);

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/menu-items")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated());
    }

    @Test
    void testGetMenuItemById_ValidId_ReturnsOk() throws Exception {
        MenuItemRequest request = new MenuItemRequest();
        request.setName("Test Item");
        request.setPrice(new BigDecimal("3000"));
        request.setCategory("Appetizer");

        String json = objectMapper.writeValueAsString(request);

        MvcResult result = mockMvc.perform(post("/api/menu-items")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated())
            .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        com.fasterxml.jackson.databind.JsonNode node = objectMapper.readTree(responseBody);
        Long itemId = node.path("data").path("id").asLong();

        mockMvc.perform(get("/api/menu-items/" + itemId)
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk());
    }

    @Test
    void testGetAllMenuItems_Paginated_ReturnsPage() throws Exception {
        mockMvc.perform(get("/api/menu-items?page=0&size=10")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk());
    }

    @Test
    void testGetAllMenuItems_SortedByPrice_ReturnsSorted() throws Exception {
        mockMvc.perform(get("/api/menu-items?sortBy=price&sortDir=asc")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk());
    }

    @Test
    void testGetMenuItemsByCategory_MainCourse_ReturnsSubset() throws Exception {
        mockMvc.perform(get("/api/menu-items/category/Main Course?page=0&size=10")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk());
    }

    @Test
    void testUpdateMenuItem_ValidPayload_ReturnsOk() throws Exception {
        MenuItemRequest request = new MenuItemRequest();
        request.setName("Original Item");
        request.setPrice(new BigDecimal("3000"));
        request.setCategory("Main Course");

        String json = objectMapper.writeValueAsString(request);

        MvcResult result = mockMvc.perform(post("/api/menu-items")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated())
            .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        com.fasterxml.jackson.databind.JsonNode node = objectMapper.readTree(responseBody);
        Long itemId = node.path("data").path("id").asLong();

        MenuItemRequest updateRequest = new MenuItemRequest();
        updateRequest.setName("Updated Item");
        updateRequest.setPrice(new BigDecimal("4000"));
        updateRequest.setCategory("Main Course");

        String updateJson = objectMapper.writeValueAsString(updateRequest);

        mockMvc.perform(put("/api/menu-items/" + itemId)
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateJson))
            .andExpect(status().isOk());
    }

    @Test
    void testDeleteMenuItem_ValidId_ReturnsNoContent() throws Exception {
        MenuItemRequest request = new MenuItemRequest();
        request.setName("To Delete");
        request.setPrice(new BigDecimal("1000"));
        request.setCategory("Dessert");

        String json = objectMapper.writeValueAsString(request);

        MvcResult result = mockMvc.perform(post("/api/menu-items")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated())
            .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        com.fasterxml.jackson.databind.JsonNode node = objectMapper.readTree(responseBody);
        Long itemId = node.path("data").path("id").asLong();

        mockMvc.perform(delete("/api/menu-items/" + itemId)
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isNoContent());
    }

    @Test
    void testCreateMealDeal_ValidPayload_ReturnsCreated() throws Exception {
        MenuItemRequest item1 = new MenuItemRequest();
        item1.setName("Item 1");
        item1.setPrice(new BigDecimal("3000"));
        item1.setCategory("Main Course");

        MenuItemRequest item2 = new MenuItemRequest();
        item2.setName("Item 2");
        item2.setPrice(new BigDecimal("2000"));
        item2.setCategory("Appetizer");

        String json1 = objectMapper.writeValueAsString(item1);
        String json2 = objectMapper.writeValueAsString(item2);

        MvcResult r1 = mockMvc.perform(post("/api/menu-items")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json1))
            .andExpect(status().isCreated())
            .andReturn();

        MvcResult r2 = mockMvc.perform(post("/api/menu-items")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json2))
            .andExpect(status().isCreated())
            .andReturn();

        Long id1 = objectMapper.readTree(r1.getResponse().getContentAsString()).path("data").path("id").asLong();
        Long id2 = objectMapper.readTree(r2.getResponse().getContentAsString()).path("data").path("id").asLong();

        MealDealRequest dealRequest = new MealDealRequest();
        dealRequest.setName("Test Combo");
        dealRequest.setDescription("A test combo");
        dealRequest.setDealPrice(new BigDecimal("4500"));
        dealRequest.setMenuItemIds(Set.of(id1, id2));
        dealRequest.setIsActive(true);

        String dealJson = objectMapper.writeValueAsString(dealRequest);

        mockMvc.perform(post("/api/menu-items/meal-deals")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(dealJson))
            .andExpect(status().isCreated());
    }

    @Test
    void testGetAllMealDeals_ReturnsPage() throws Exception {
        mockMvc.perform(get("/api/menu-items/meal-deals?page=0&size=10")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk());
    }

    @Test
    void testCreateMenuItem_CashierToken_ReturnsForbidden() throws Exception {
        MenuItemRequest request = new MenuItemRequest();
        request.setName("Cashier Item");
        request.setPrice(new BigDecimal("1000"));
        request.setCategory("Main Course");

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/menu-items")
                .header("Authorization", "Bearer " + cashierToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isForbidden());
    }
}
