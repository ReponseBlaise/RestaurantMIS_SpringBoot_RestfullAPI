package com.restaurant.controller;

import com.restaurant.dto.request.LoginRequest;
import com.restaurant.dto.request.UserRequest;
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

import java.util.Map;

import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
class UserControllerTest {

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
    private Long managerId;
    private Long waiterId;
    private Long cashierId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
            .apply(SecurityMockMvcConfigurers.springSecurity())
            .build();
        userRepository.deleteAll();

        // Create admin user for login tests
        User admin = User.builder()
            .username("admin")
            .password(passwordEncoder.encode("admin123"))
            .fullName("Admin User")
            .role(User.UserRole.MANAGER)
            .phone("+250781234567")
            .email("admin@yummykitchen.rw")
            .isActive(true)
            .build();
        userRepository.save(admin);

        User manager = User.builder()
            .username("manager_test")
            .password(passwordEncoder.encode("pass123"))
            .fullName("Test Manager")
            .role(User.UserRole.MANAGER)
            .phone("+250788000001")
            .email("manager@test.com")
            .isActive(true)
            .build();
        manager = userRepository.save(manager);
        this.managerId = manager.getId();

        User waiter = User.builder()
            .username("waiter_test")
            .password(passwordEncoder.encode("pass123"))
            .fullName("Test Waiter")
            .role(User.UserRole.WAITER)
            .phone("+250788000002")
            .email("waiter@test.com")
            .isActive(true)
            .build();
        waiter = userRepository.save(waiter);
        this.waiterId = waiter.getId();

        User cashier = User.builder()
            .username("cashier_test")
            .password(passwordEncoder.encode("pass123"))
            .fullName("Test Cashier")
            .role(User.UserRole.CASHIER)
            .phone("+250788000003")
            .email("cashier@test.com")
            .isActive(true)
            .build();
        cashier = userRepository.save(cashier);
        this.cashierId = cashier.getId();

        managerToken = jwtUtil.generateToken("manager_test", "MANAGER");
        waiterToken = jwtUtil.generateToken("waiter_test", "WAITER");
        cashierToken = jwtUtil.generateToken("cashier_test", "CASHIER");
    }

    @Test
    void testLogin_ValidCredentials_ReturnsToken() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setUsername("admin");
        request.setPassword("admin123");

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/users/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isOk());
    }

    @Test
    void testLogin_InvalidPassword_ReturnsError() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setUsername("admin");
        request.setPassword("wrongpassword");

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/users/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isBadRequest());
    }

    @Test
    void testGetAllUsers_ManagerToken_ReturnsUsers() throws Exception {
        mockMvc.perform(get("/api/users")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk());
    }

    @Test
    void testGetAllUsers_WaiterToken_ReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/users")
                .header("Authorization", "Bearer " + waiterToken))
            .andExpect(status().isForbidden());
    }

    @Test
    void testCreateUser_ValidPayload_ReturnsCreated() throws Exception {
        UserRequest request = new UserRequest();
        request.setUsername("newuser");
        request.setPassword("password123");
        request.setFullName("New User");
        request.setRole(User.UserRole.WAITER);
        request.setPhone("+250788000004");
        request.setEmail("newuser@test.com");

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/users")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated());
    }

    @Test
    void testCreateUser_DuplicateUsername_ReturnsBadRequest() throws Exception {
        UserRequest request = new UserRequest();
        request.setUsername("manager_test");
        request.setPassword("password123");
        request.setFullName("Duplicate");
        request.setRole(User.UserRole.WAITER);
        request.setPhone("+250788000005");
        request.setEmail("dup@test.com");

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/users")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isBadRequest());
    }

    @Test
    void testGetUserById_NonExistent_ReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/users/99999")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isNotFound());
    }

    @Test
    void testGetAllUsers_Paginated_ReturnsPage() throws Exception {
        mockMvc.perform(get("/api/users?page=0&size=10")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk());
    }

    @Test
    void testGetAllUsers_Sorted_ReturnsSorted() throws Exception {
        mockMvc.perform(get("/api/users?sortBy=fullName&sortDir=asc")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk());
    }

    @Test
    void testUpdateUser_ValidPayload_ReturnsOk() throws Exception {
        UserRequest request = new UserRequest();
        request.setUsername("manager_test");
        request.setPassword("newpass123");
        request.setFullName("Updated Manager");
        request.setRole(User.UserRole.MANAGER);
        request.setPhone("+250788000001");
        request.setEmail("manager@test.com");

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(put("/api/users/" + managerId)
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isOk());
    }

    @Test
    void testUpdateUser_DuplicateUsername_ReturnsBadRequest() throws Exception {
        User otherUser = User.builder()
            .username("otheruser")
            .password(passwordEncoder.encode("pass123"))
            .fullName("Other User")
            .role(User.UserRole.WAITER)
            .phone("+250788000006")
            .email("other@test.com")
            .isActive(true)
            .build();
        userRepository.save(otherUser);

        UserRequest request = new UserRequest();
        request.setUsername("otheruser");
        request.setPassword("pass123");
        request.setFullName("Updated");
        request.setRole(User.UserRole.WAITER);
        request.setPhone("+250788000001");
        request.setEmail("manager@test.com");

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(put("/api/users/" + managerId)
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isBadRequest());
    }

    @Test
    void testToggleUserActive_ValidId_ReturnsOk() throws Exception {
        User userToToggle = User.builder()
            .username("totoggle")
            .password(passwordEncoder.encode("pass123"))
            .fullName("To Toggle")
            .role(User.UserRole.WAITER)
            .phone("+250788000007")
            .email("totoggle@test.com")
            .isActive(true)
            .build();
        userToToggle = userRepository.save(userToToggle);

        mockMvc.perform(patch("/api/users/" + userToToggle.getId() + "/toggle-active")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk());
    }

    @Test
    void testToggleUserActive_NonExistentId_ReturnsNotFound() throws Exception {
        mockMvc.perform(patch("/api/users/99999/toggle-active")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isNotFound());
    }

    @Test
    void testGetAllUsers_NoToken_ReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/users"))
            .andExpect(status().isUnauthorized());
    }
}
