package com.restaurant.repository;

import com.restaurant.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
class UserRepositoryIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void testFindByUsername_ExistingUser_ReturnsUser() {
        User user = User.builder()
            .username("testuser")
            .password("password")
            .fullName("Test User")
            .role(User.UserRole.WAITER)
            .phone("+250788000001")
            .email("test@test.com")
            .isActive(true)
            .build();
        userRepository.save(user);

        var found = userRepository.findByUsername("testuser");
        assertTrue(found.isPresent());
        assertEquals("testuser", found.get().getUsername());
    }

    @Test
    void testExistsByUsername_ExistingUsername_ReturnsTrue() {
        User user = User.builder()
            .username("existinguser")
            .password("password")
            .fullName("Existing User")
            .role(User.UserRole.MANAGER)
            .phone("+250788000002")
            .email("existing@test.com")
            .isActive(true)
            .build();
        userRepository.save(user);

        assertTrue(userRepository.existsByUsername("existinguser"));
    }

    @Test
    void testExistsByEmail_ExistingEmail_ReturnsTrue() {
        User user = User.builder()
            .username("emailuser")
            .password("password")
            .fullName("Email User")
            .role(User.UserRole.CASHIER)
            .phone("+250788000003")
            .email("email@test.com")
            .isActive(true)
            .build();
        userRepository.save(user);

        assertTrue(userRepository.existsByEmail("email@test.com"));
    }
}
