package com.restaurant.config;

import com.restaurant.model.MenuItem;
import com.restaurant.model.User;
import com.restaurant.repository.MenuItemRepository;
import com.restaurant.repository.UserRepository;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final MenuItemRepository menuItemRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        User admin = userRepository.findByUsername("admin").orElseGet(() -> User.builder()
            .username("admin")
            .fullName("Yummy Kitchen Manager")
            .role(User.UserRole.MANAGER)
            .phone("+250781234567")
            .email("admin@yummykitchen.rw")
            .isActive(true)
            .build());
        admin.setPassword(passwordEncoder.encode("admin123"));
        admin.setRole(User.UserRole.MANAGER);
        admin.setIsActive(true);
        userRepository.save(admin);

        if (menuItemRepository.count() == 0) {
            // Rwandan
            menuItemRepository.save(MenuItem.builder()
                .name("Isombe")
                .description("Cassava leaves cooked with palm oil, peanut butter, and smoked fish")
                .price(new BigDecimal("3500"))
                .category("Main Course")
                .preparationTime(45)
                .build());

            menuItemRepository.save(MenuItem.builder()
                .name("Brochettes")
                .description("Grilled beef or goat skewers served with fries and pili pili")
                .price(new BigDecimal("4500"))
                .category("Main Course")
                .preparationTime(30)
                .build());

            menuItemRepository.save(MenuItem.builder()
                .name("Ugali")
                .description("Maize porridge served with meat stew")
                .price(new BigDecimal("2500"))
                .category("Main Course")
                .preparationTime(20)
                .build());

            menuItemRepository.save(MenuItem.builder()
                .name("Sambaza")
                .description("Fried small lake fish served with chili sauce")
                .price(new BigDecimal("3000"))
                .category("Appetizer")
                .preparationTime(25)
                .build());

            // Arabic
            menuItemRepository.save(MenuItem.builder()
                .name("Hummus")
                .description("Chickpea dip with tahini, lemon, garlic, and olive oil")
                .price(new BigDecimal("3500"))
                .category("Appetizer")
                .preparationTime(15)
                .build());

            menuItemRepository.save(MenuItem.builder()
                .name("Shawarma")
                .description("Marinated chicken wrap with garlic sauce, pickles, and vegetables")
                .price(new BigDecimal("5000"))
                .category("Main Course")
                .preparationTime(25)
                .build());

            menuItemRepository.save(MenuItem.builder()
                .name("Falafel")
                .description("Deep-fried chickpea patties served with tahini sauce")
                .price(new BigDecimal("3000"))
                .category("Appetizer")
                .preparationTime(20)
                .build());

            menuItemRepository.save(MenuItem.builder()
                .name("Kebab")
                .description("Grilled lamb skewers with rice and grilled vegetables")
                .price(new BigDecimal("6000"))
                .category("Main Course")
                .preparationTime(35)
                .build());

            // American
            menuItemRepository.save(MenuItem.builder()
                .name("Cheeseburger")
                .description("Beef patty with cheese, lettuce, tomato, and special sauce")
                .price(new BigDecimal("5500"))
                .category("Main Course")
                .preparationTime(20)
                .build());

            menuItemRepository.save(MenuItem.builder()
                .name("BBQ Ribs")
                .description("Slow-cooked pork ribs with barbecue sauce and coleslaw")
                .price(new BigDecimal("8500"))
                .category("Main Course")
                .preparationTime(40)
                .build());

            menuItemRepository.save(MenuItem.builder()
                .name("Buffalo Wings")
                .description("Spicy chicken wings with blue cheese dip and celery sticks")
                .price(new BigDecimal("4500"))
                .category("Appetizer")
                .preparationTime(25)
                .build());

            menuItemRepository.save(MenuItem.builder()
                .name("Apple Pie")
                .description("Classic American apple pie with vanilla ice cream")
                .price(new BigDecimal("3500"))
                .category("Dessert")
                .preparationTime(10)
                .build());
        }
    }
}
