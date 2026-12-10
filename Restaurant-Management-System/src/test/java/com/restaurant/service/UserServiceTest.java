package com.restaurant.service;

import com.restaurant.dto.request.LoginRequest;
import com.restaurant.dto.request.UserRequest;
import com.restaurant.dto.response.UserResponse;
import com.restaurant.exception.BadRequestException;
import com.restaurant.exception.ResourceNotFoundException;
import com.restaurant.model.User;
import com.restaurant.repository.UserRepository;
import com.restaurant.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private User activeWaiter;
    private User inactiveWaiter;
    private User manager;

    @BeforeEach
    void setUp() {
        activeWaiter = User.builder()
            .id(1L)
            .username("waiter1")
            .password("encoded")
            .fullName("John Waiter")
            .role(User.UserRole.WAITER)
            .phone("0788000001")
            .email("waiter@test.com")
            .isActive(true)
            .build();

        inactiveWaiter = User.builder()
            .id(2L)
            .username("inactive_user")
            .password("encoded")
            .fullName("Inactive User")
            .role(User.UserRole.WAITER)
            .phone("0788000002")
            .email("inactive@test.com")
            .isActive(false)
            .build();

        manager = User.builder()
            .id(3L)
            .username("manager1")
            .password("encoded")
            .fullName("Bob Manager")
            .role(User.UserRole.MANAGER)
            .phone("0788000003")
            .email("manager@test.com")
            .isActive(true)
            .build();
    }

    @Test
    void testCreateUser_UsernameAndEmailFree_UserSaved() {
        UserRequest request = new UserRequest();
        request.setUsername("newuser");
        request.setPassword("password123");
        request.setFullName("New User");
        request.setRole(User.UserRole.WAITER);
        request.setPhone("0788000004");
        request.setEmail("new@test.com");

        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("new@test.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });

        UserResponse response = userService.createUser(request);

        assertNotNull(response);
        assertEquals("newuser", response.getUsername());
        verify(userRepository).existsByUsername("newuser");
        verify(userRepository).existsByEmail("new@test.com");
    }

    @Test
    void testCreateUser_UsernameAlreadyExists_BadRequest() {
        UserRequest request = new UserRequest();
        request.setUsername("waiter1");

        when(userRepository.existsByUsername("waiter1")).thenReturn(true);

        BadRequestException ex = assertThrows(BadRequestException.class,
            () -> userService.createUser(request));
        assertTrue(ex.getMessage().contains("username") || ex.getMessage().contains("Username"));
    }

    @Test
    void testCreateUser_EmailAlreadyExists_BadRequest() {
        UserRequest request = new UserRequest();
        request.setUsername("newuser");
        request.setEmail("waiter@test.com");

        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("waiter@test.com")).thenReturn(true);

        BadRequestException ex = assertThrows(BadRequestException.class,
            () -> userService.createUser(request));
        assertTrue(ex.getMessage().contains("email") || ex.getMessage().contains("Email"));
    }

    @Test
    void testCreateUser_NoEmail_NoEmailCheck() {
        UserRequest request = new UserRequest();
        request.setUsername("newuser");
        request.setPassword("password123");
        request.setFullName("New User");
        request.setRole(User.UserRole.WAITER);
        request.setPhone("0788000004");

        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });

        assertDoesNotThrow(() -> userService.createUser(request));
        verify(userRepository, never()).existsByEmail(anyString());
    }

    @Test
    void testAuthenticateUser_InactiveAccount_BadRequest() {
        LoginRequest request = new LoginRequest();
        request.setUsername("inactive_user");
        request.setPassword("password");

        when(userRepository.findByUsername("inactive_user")).thenReturn(Optional.of(inactiveWaiter));
        when(passwordEncoder.matches("password", "encoded")).thenReturn(true);

        BadRequestException ex = assertThrows(BadRequestException.class,
            () -> userService.authenticateUser(request));
        assertTrue(ex.getMessage().contains("inactive") || ex.getMessage().contains("deactivated"));
    }

    @Test
    void testAuthenticateUser_WrongPassword_BadRequest() {
        LoginRequest request = new LoginRequest();
        request.setUsername("waiter1");
        request.setPassword("wrong");

        when(userRepository.findByUsername("waiter1")).thenReturn(Optional.of(activeWaiter));
        when(passwordEncoder.matches("wrong", "encoded")).thenReturn(false);

        BadRequestException ex = assertThrows(BadRequestException.class,
            () -> userService.authenticateUser(request));
        assertTrue(ex.getMessage().contains("Invalid username or password"));
    }

    @Test
    void testAuthenticateUser_ValidCredentials_AuthResponseWithToken() {
        LoginRequest request = new LoginRequest();
        request.setUsername("waiter1");
        request.setPassword("password");

        when(userRepository.findByUsername("waiter1")).thenReturn(Optional.of(activeWaiter));
        when(passwordEncoder.matches("password", "encoded")).thenReturn(true);
        when(jwtUtil.generateToken("waiter1", "WAITER")).thenReturn("fake-token");

        UserResponse response = userService.authenticateUser(request);

        assertNotNull(response);
        assertEquals("fake-token", response.getToken());
        assertEquals("waiter1", response.getUsername());
    }

    @Test
    void testUpdateUser_AnotherUsersUsername_BadRequest() {
        UserRequest request = new UserRequest();
        request.setUsername("manager1");
        request.setFullName("Updated");
        request.setPhone("0788000001");
        request.setEmail("waiter@test.com");
        request.setRole(User.UserRole.WAITER);

        when(userRepository.findById(1L)).thenReturn(Optional.of(activeWaiter));
        when(userRepository.existsByUsername("manager1")).thenReturn(true);

        BadRequestException ex = assertThrows(BadRequestException.class,
            () -> userService.updateUser(1L, request));
        assertTrue(ex.getMessage().contains("username") || ex.getMessage().contains("Username"));
    }

    @Test
    void testUpdateUser_KeepsOwnUsername_UserUpdated() {
        UserRequest request = new UserRequest();
        request.setUsername("waiter1");
        request.setFullName("Updated Waiter");
        request.setPhone("0788000001");
        request.setEmail("waiter@test.com");
        request.setRole(User.UserRole.WAITER);

        when(userRepository.findById(1L)).thenReturn(Optional.of(activeWaiter));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse response = userService.updateUser(1L, request);

        assertNotNull(response);
        assertEquals("Updated Waiter", response.getFullName());
    }

    @Test
    void testDeleteUser_NonExistentUser_ResourceNotFound() {
        when(userRepository.existsById(999L)).thenReturn(false);

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
            () -> userService.deleteUser(999L));
        assertTrue(ex.getMessage().contains("User not found"));
    }
}
