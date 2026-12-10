package com.restaurant.service;

import com.restaurant.dto.request.CustomerRequest;
import com.restaurant.exception.BadRequestException;
import com.restaurant.exception.ResourceNotFoundException;
import com.restaurant.model.Customer;
import com.restaurant.model.Location;
import com.restaurant.repository.CustomerRepository;
import com.restaurant.repository.LocationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private LocationRepository locationRepository;

    @InjectMocks
    private CustomerService customerService;

    private Customer existingCustomer;
    private Location kigaliVillage;

    @BeforeEach
    void setUp() {
        kigaliVillage = Location.builder()
            .id(1L)
            .name("Nyarugenge")
            .type(Location.LocationType.VILLAGE)
            .build();

        existingCustomer = Customer.builder()
            .id(1L)
            .name("Patrick Habimana")
            .phone("+250788000001")
            .email("patrick@test.com")
            .streetAddress("KG 123 St")
            .village(kigaliVillage)
            .build();
    }

    @Test
    void testCreateCustomer_DuplicatePhone_BadRequest() {
        CustomerRequest request = new CustomerRequest();
        request.setName("New Customer");
        request.setPhone("+250788000001");
        request.setEmail("new@test.com");

        when(customerRepository.existsByPhone("+250788000001")).thenReturn(true);

        BadRequestException ex = assertThrows(BadRequestException.class,
            () -> customerService.createCustomer(request));
        assertTrue(ex.getMessage().contains("phone") || ex.getMessage().contains("Phone"));
    }

    @Test
    void testGetCustomersByProvince_Kigali_ReturnsKigaliCustomers() {
        when(customerRepository.findByProvince("Kigali")).thenReturn(List.of(existingCustomer));

        List<Customer> result = customerService.getCustomersByProvince("Kigali");

        assertEquals(1, result.size());
        assertEquals("Patrick Habimana", result.get(0).getName());
        verify(customerRepository).findByProvince("Kigali");
    }

    @Test
    void testCreateCustomer_ValidPayload_CustomerSaved() {
        CustomerRequest request = new CustomerRequest();
        request.setName("New Customer");
        request.setPhone("+250788000004");
        request.setEmail("new@test.com");
        request.setVillageId(1L);

        when(customerRepository.existsByPhone("+250788000004")).thenReturn(false);
        when(locationRepository.findById(1L)).thenReturn(Optional.of(kigaliVillage));
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> {
            Customer c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        Customer result = customerService.createCustomer(request);

        assertNotNull(result);
        assertEquals("New Customer", result.getName());
        assertEquals("+250788000004", result.getPhone());
    }

    @Test
    void testGetCustomerById_NonExistent_ResourceNotFound() {
        when(customerRepository.findById(999L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
            () -> customerService.getCustomerById(999L));
        assertTrue(ex.getMessage().contains("Customer not found"));
    }

    @Test
    void testUpdateCustomer_DuplicatePhone_BadRequest() {
        CustomerRequest request = new CustomerRequest();
        request.setName("Updated");
        request.setPhone("+250788000002");
        request.setEmail("updated@test.com");

        when(customerRepository.findById(1L)).thenReturn(Optional.of(existingCustomer));
        when(customerRepository.existsByPhone("+250788000002")).thenReturn(true);

        BadRequestException ex = assertThrows(BadRequestException.class,
            () -> customerService.updateCustomer(1L, request));
        assertTrue(ex.getMessage().contains("phone") || ex.getMessage().contains("Phone"));
    }

    @Test
    void testDeleteCustomer_NonExistent_ResourceNotFound() {
        when(customerRepository.existsById(999L)).thenReturn(false);

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
            () -> customerService.deleteCustomer(999L));
        assertTrue(ex.getMessage().contains("Customer not found"));
    }
}
