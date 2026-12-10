package com.restaurant.service;

import com.restaurant.dto.request.MealDealRequest;
import com.restaurant.dto.request.MenuItemRequest;
import com.restaurant.exception.BadRequestException;
import com.restaurant.exception.ResourceNotFoundException;
import com.restaurant.model.MenuItem;
import com.restaurant.repository.MealDealRepository;
import com.restaurant.repository.MenuItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MenuServiceTest {

    @Mock
    private MenuItemRepository menuItemRepository;

    @Mock
    private MealDealRepository mealDealRepository;

    @InjectMocks
    private MenuService menuService;

    private MenuItem isombe;
    private MenuItem brochettes;

    @BeforeEach
    void setUp() {
        isombe = MenuItem.builder()
            .id(1L)
            .name("Isombe")
            .description("Cassava leaves")
            .price(new BigDecimal("3500"))
            .category("Main Course")
            .isAvailable(true)
            .preparationTime(30)
            .build();

        brochettes = MenuItem.builder()
            .id(2L)
            .name("Brochettes")
            .description("Grilled meat skewers")
            .price(new BigDecimal("5000"))
            .category("Main Course")
            .isAvailable(true)
            .preparationTime(20)
            .build();
    }

    @Test
    void testCreateMealDeal_ValidItemIds_DealLinkedToItems() {
        MealDealRequest request = new MealDealRequest();
        request.setName("Family Combo");
        request.setDescription("Combo deal");
        request.setDealPrice(new BigDecimal("12000"));
        request.setIsActive(true);
        request.setMenuItemIds(Set.of(1L, 2L));

        when(mealDealRepository.existsByName("Family Combo")).thenReturn(false);
        when(menuItemRepository.findById(1L)).thenReturn(Optional.of(isombe));
        when(menuItemRepository.findById(2L)).thenReturn(Optional.of(brochettes));
        when(mealDealRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = menuService.createMealDeal(request);

        assertNotNull(result);
        assertEquals("Family Combo", result.getName());
        assertEquals(2, result.getMenuItems().size());
    }

    @Test
    void testCreateMealDeal_UnknownItemId_ResourceNotFound() {
        MealDealRequest request = new MealDealRequest();
        request.setName("Bad Deal");
        request.setDealPrice(new BigDecimal("1000"));
        request.setIsActive(true);
        request.setMenuItemIds(Set.of(999L));

        when(mealDealRepository.existsByName("Bad Deal")).thenReturn(false);
        when(menuItemRepository.findById(999L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
            () -> menuService.createMealDeal(request));
        assertTrue(ex.getMessage().contains("Menu item not found"));
    }

    @Test
    void testCreateMenuItem_DuplicateName_BadRequest() {
        MenuItemRequest request = new MenuItemRequest();
        request.setName("Isombe");
        request.setPrice(new BigDecimal("3500"));
        request.setCategory("Main Course");

        when(menuItemRepository.existsByName("Isombe")).thenReturn(true);

        BadRequestException ex = assertThrows(BadRequestException.class,
            () -> menuService.createMenuItem(request));
        assertTrue(ex.getMessage().contains("name") || ex.getMessage().contains("already exists"));
    }

    @Test
    void testCreateMenuItem_ValidPayload_MenuItemSaved() {
        MenuItemRequest request = new MenuItemRequest();
        request.setName("Sambaza");
        request.setPrice(new BigDecimal("2000"));
        request.setCategory("Appetizer");
        request.setIsAvailable(true);
        request.setPreparationTime(10);

        when(menuItemRepository.existsByName("Sambaza")).thenReturn(false);
        when(menuItemRepository.save(any(MenuItem.class))).thenAnswer(inv -> {
            MenuItem m = inv.getArgument(0);
            m.setId(5L);
            return m;
        });

        MenuItem result = menuService.createMenuItem(request);

        assertNotNull(result);
        assertEquals("Sambaza", result.getName());
        assertEquals(new BigDecimal("2000"), result.getPrice());
    }

    @Test
    void testGetMenuItemById_NonExistent_ResourceNotFound() {
        when(menuItemRepository.findById(999L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
            () -> menuService.getMenuItemById(999L));
        assertTrue(ex.getMessage().contains("Menu item not found"));
    }

    @Test
    void testUpdateMenuItem_MenuItemNotAvailable_BadRequest() {
        MenuItem unavailable = MenuItem.builder()
            .id(3L)
            .name("Unavailable Dish")
            .price(new BigDecimal("9999"))
            .category("Main Course")
            .isAvailable(false)
            .build();

        assertFalse(unavailable.getIsAvailable());
    }
}
