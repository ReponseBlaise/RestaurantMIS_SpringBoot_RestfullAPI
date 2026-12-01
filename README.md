# RESTAURANT MANAGEMENT SYSTEM - PROJECT DOCUMENTATION & TEST PLAN GUIDE

## Spring Boot RESTful API

**Student ID:** 26229  
**Technology:** Spring Boot 4.0.3, Java 25, PostgreSQL  
**Build Tool:** Maven 3.8+  
**Test Framework:** Spring Boot Test, JUnit 5, H2 (in-memory test DB)

---

# TABLE OF CONTENTS

1. [Project Overview](#1-project-overview)
2. [Technology Stack](#2-technology-stack)
3. [Project Structure](#3-project-structure)
4. [Database Architecture & Entity Relationships](#4-database-architecture)
5. [Security Model & Role-Based Access Control](#5-security-model)
6. [API Endpoints & Request/Response Schemas](#6-api-endpoints)
7. [Business Rules & Validation](#7-business-rules)
8. [Test Strategy](#8-test-strategy)
9. [Test Scenarios by Module](#9-test-scenarios-by-module)
10. [Test Data Requirements](#10-test-data-requirements)
11. [Error Handling & Expected Responses](#11-error-handling)
12. [Test Environment Setup](#12-test-environment-setup)
13. [Test Coverage Checklist](#13-test-coverage-checklist)

---

## 1. PROJECT OVERVIEW

The Restaurant Management System is a comprehensive RESTful API built with Spring Boot that manages restaurant operations including user management, menu items, customer orders, and receipt generation. The system implements role-based access control with three user types: MANAGER, WAITER, and CASHIER.

### Key Objectives:
- Implement complete CRUD operations for all entities
- Demonstrate all database relationship types (One-to-One, One-to-Many, Many-to-Many)
- Provide pagination and sorting for all list endpoints
- Enable location-based queries using province/district/sector/cell/village fields
- Generate and download order receipts (PDF via iText7)
- Use Rwandan context (dishes, currency RWF, locations)
- JWT-based stateless authentication
- Global exception handling

---

## 2. TECHNOLOGY STACK

| Layer | Technology | Version |
|-------|-----------|---------|
| Backend Framework | Spring Boot | 4.0.3 |
| Language | Java | 25 (pom: 17) |
| ORM | Spring Data JPA / Hibernate | - |
| Web | Spring Web (REST) | - |
| Security | Spring Security + JWT (jjwt) | 0.12.3 |
| Validation | Spring Validation (jakarta.validation) | - |
| Database (prod) | PostgreSQL | 12+ |
| Database (test) | H2 (in-memory) | - |
| PDF Generation | iText7 Core | 8.0.2 |
| Build | Maven | 3.8+ |
| Code Reduction | Lombok | 1.18.42 |

---

## 3. PROJECT STRUCTURE

```
Restaurant-Management-System/
├── src/main/java/com/restaurant/
│   ├── RestaurantManagementSystemApplication.java  [Main Application]
│   │
│   ├── config/
│   │   ├── SecurityConfig.java          [Spring Security filter chain]
│   │   ├── PasswordConfig.java          [Password encoder bean]
│   │   ├── DataSeeder.java              [Sample data loader]
│   │   └── CorsConfig.java              [CORS configuration]
│   │
│   ├── controller/                      [REST Controllers]
│   │   ├── UserController.java          [User mgmt + login]
│   │   ├── CustomerController.java      [Customer + location queries]
│   │   ├── AddressController.java       [Address management]
│   │   ├── MenuController.java          [Menu items + meal deals]
│   │   ├── OrderController.java         [Order processing]
│   │   ├── ReceiptController.java       [Receipt generation + download]
│   │   ├── LocationController.java      [Location management]
│   │   ├── EmployeeAnalysisController.java [Employee analytics]
│   │   └── DashboardController.java     [Dashboard stats]
│   │
│   ├── model/                           [JPA Entities]
│   │   ├── User.java                    [System users + roles]
│   │   ├── Customer.java                [Restaurant customers]
│   │   ├── Address.java                 [Customer addresses]
│   │   ├── Location.java                [Province/district/sector/cell/village]
│   │   ├── MenuItem.java                [Menu items]
│   │   ├── MealDeal.java                [Combo deals]
│   │   ├── Order.java                   [Customer orders]
│   │   ├── OrderItem.java               [Order line items]
│   │   ├── Receipt.java                 [Payment receipts]
│   │   ├── OrderStatusHistory.java      [Status tracking]
│   │   ├── InventoryItem.java           [Inventory stock]
│   │   └── StockMovement.java           [Stock movements]
│   │
│   ├── repository/                      [Data Access Layer]
│   │   ├── UserRepository.java
│   │   ├── CustomerRepository.java
│   │   ├── AddressRepository.java
│   │   ├── LocationRepository.java
│   │   ├── MenuItemRepository.java
│   │   ├── MealDealRepository.java
│   │   ├── OrderRepository.java
│   │   ├── OrderItemRepository.java
│   │   ├── ReceiptRepository.java
│   │   ├── InventoryRepository.java
│   │   └── StockMovementRepository.java
│   │
│   ├── service/                         [Business Logic]
│   │   ├── UserService.java
│   │   ├── CustomerService.java
│   │   ├── AddressService.java
│   │   ├── MenuService.java
│   │   ├── OrderReceiptService.java     [Orders + Receipts]
│   │   ├── LocationService.java
│   │   ├── InventoryService.java
│   │   └── EmployeeAnalysisService.java
│   │
│   ├── dto/                             [Data Transfer Objects]
│   │   ├── request/
│   │   │   ├── UserRequest.java
│   │   │   ├── LoginRequest.java
│   │   │   ├── CustomerRequest.java
│   │   │   ├── AddressRequest.java
│   │   │   ├── LocationRequest.java
│   │   │   ├── MenuItemRequest.java
│   │   │   ├── MealDealRequest.java
│   │   │   ├── OrderRequest.java (+ OrderItemRequest inner)
│   │   │   ├── StockMovementRequest.java
│   │   │   └── InventoryItemRequest.java
│   │   └── response/
│   │       ├── UserResponse.java
│   │       ├── OrderResponse.java (+ OrderItemResponse inner)
│   │       ├── ReceiptResponse.java
│   │       ├── CustomerResponse.java
│   │       ├── MenuItemResponse.java
│   │       ├── MealDealResponse.java
│   │       ├── LocationResponse.java
│   │       ├── InventoryItemResponse.java
│   │       ├── DashboardResponse.java
│   │       ├── EmployeeAnalysisDto.java
│   │       ├── AuthResponse.java
│   │       └── ApiResponse.java         [Generic wrapper]
│   │
│   ├── exception/                       [Error Handling]
│   │   ├── ResourceNotFoundException.java
│   │   ├── BadRequestException.java
│   │   └── GlobalExceptionHandler.java
│   │
│   └── security/
│       ├── JwtUtil.java                 [JWT token generation/validation]
│       └── JwtAuthFilter.java           [JWT authentication filter]
│
├── src/main/resources/
│   └── application.properties           [Configuration]
│
├── pom.xml                              [Maven dependencies]
├── README.md                            [This file]
├── ERD_DOCUMENTATION.md                 [Database relationships]
├── API_TESTING_GUIDE.md                 [Testing scenarios]
├── ASSESSMENT_CRITERIA.md               [Requirements coverage]
├── QUICK_START.md                       [Setup guide]
└── database_schema.sql                  [SQL schema]
```

---

## 4. DATABASE ARCHITECTURE & ENTITY RELATIONSHIPS

### Tables (11 tables + 1 join table)

| Table | Description | Key Columns |
|-------|-------------|-------------|
| users | System users | id(PK), username(UNIQUE), password, full_name, role(MANAGER/WAITER/CASHIER), phone, email, is_active, created_at |
| customers | Restaurant customers | id(PK), name, phone(UNIQUE), email, address, created_at |
| addresses | Customer addresses | id(PK), customer_id(FK), province, city, district, street_address, postal_code, is_default, created_at |
| locations | Rwandan locations | id(PK), province, district, sector, cell, village |
| menu_items | Food & beverage items | id(PK), name, description, price(RWF), category, is_available, preparation_time, created_at |
| meal_deals | Combo deals | id(PK), name, description, deal_price(RWF), is_active, created_at |
| meal_deal_items | Join table | meal_deal_id(FK), menu_item_id(FK), PK(composite) |
| orders | Customer orders | id(PK), order_number(UNIQUE), customer_id(FK), waiter_id(FK), table_number, order_date, total_amount, status, payment_method, payment_status, created_at |
| order_items | Order line items | id(PK), order_id(FK), menu_item_id(FK), quantity, unit_price, subtotal, special_instructions |
| receipts | Payment receipts | id(PK), order_id(FK,UNIQUE), receipt_number(UNIQUE), generated_by(FK), pdf_path, generated_at, total_amount, tax_amount(18% VAT), discount_amount |
| inventory_items | Stock items | id(PK), name, quantity, unit, min_threshold, reorder_point, unit_cost, created_at |
| stock_movements | Stock history | id(PK), inventory_item_id(FK), movement_type(IN/OUT), quantity, reference, created_at |

### Relationships

| # | Type | Relationship | FK | Cascade |
|---|------|-------------|-----|---------|
| 1 | One-to-Many | User(waiter) → Orders | orders.waiter_id → users.id | NONE |
| 2 | One-to-Many | User(cashier) → Receipts | receipts.generated_by → users.id | NONE |
| 3 | One-to-Many | Customer → Orders | orders.customer_id → customers.id | NONE |
| 4 | One-to-Many | Customer → Addresses | addresses.customer_id → customers.id | ALL (delete customer → delete addresses) |
| 5 | One-to-Many | Order → OrderItems | order_items.order_id → orders.id | ALL |
| 6 | One-to-Many | MenuItem → OrderItems | order_items.menu_item_id → menu_items.id | NONE |
| 7 | One-to-One | Order ↔ Receipt | receipts.order_id → orders.id (UNIQUE) | ALL |
| 8 | Many-to-Many | MenuItem ↔ MealDeal | meal_deal_items join table | NONE |
| 9 | One-to-Many | Location → Customers (implied via address fields) | - | - |
| 10 | One-to-Many | InventoryItem → StockMovements | stock_movements.inventory_item_id → inventory_items.id | - |

---

## 5. SECURITY MODEL & ROLE-BASED ACCESS CONTROL

Authentication: Stateless JWT. Login endpoint `/api/users/login` is permitAll. All other endpoints require JWT.

Security rules (`SecurityConfig.java`):

| Endpoint Pattern | Method | Allowed Roles |
|-----------------|--------|---------------|
| `/api/users/login` | POST | permitAll |
| `/api/users/**` | all | MANAGER |
| `GET /api/menu-items/**` | GET | MANAGER, WAITER, CASHIER |
| `/api/menu-items/**` (non-GET) | POST/PUT/DELETE | MANAGER |
| `GET /api/customers/**` | GET | MANAGER, WAITER, CASHIER |
| `/api/customers/**` (non-GET) | POST/PUT/DELETE | MANAGER |
| `/api/locations/**` | all | MANAGER |
| `/api/dashboard/**` | all | MANAGER, WAITER, CASHIER |
| `/api/employees/**` | all | MANAGER |
| `/api/orders/**` | all | MANAGER, WAITER, CASHIER |
| `/api/receipts/**` | all | MANAGER, CASHIER |
| any other | all | authenticated |

Additional service-level role checks:
- **Create order**: waiterId must be WAITER or MANAGER (`X-User-Id` header)
- **Generate receipt**: cashierId must be CASHIER or MANAGER (`X-User-Id` header)
- **Create user**: MANAGER only (@PreAuthorize)

### Test Users (seeded by DataSeeder)
| Role | Username | Password | Purpose |
|------|----------|----------|---------|
| MANAGER | manager | password | Full access |
| WAITER | waiter | password | Orders, read menu/customers |
| CASHIER | cashier | password | Receipts, read orders |

---

## 6. API ENDPOINTS & REQUEST/RESPONSE SCHEMAS

All responses wrapped in `ApiResponse<T>`: `{ success, message, data, timestamp }`.

### 6.1 Authentication
| Method | Endpoint | Request Body | Role | Description |
|--------|----------|--------------|------|-------------|
| POST | `/api/users/login` | `LoginRequest{username, password}` | permitAll | Authenticate, returns JWT token |

### 6.2 User Management (MANAGER only)
| Method | Endpoint | Request Body | Description |
|--------|----------|--------------|-------------|
| POST | `/api/users` | `UserRequest{username,password,fullName,role,phone,email}` | Create user |
| GET | `/api/users/{id}` | - | Get user by id |
| GET | `/api/users?page=&size=&sortBy=&sortDir=` | - | List users (paginated) |
| PUT | `/api/users/{id}` | `UserRequest` | Update user |
| DELETE | `/api/users/{id}` | - | Delete user |

**Validation:** username unique, email unique (if provided), role ∈ {MANAGER, WAITER, CASHIER}

### 6.3 Customer Management
| Method | Endpoint | Request Body | Description |
|--------|----------|--------------|-------------|
| POST | `/api/customers` | `CustomerRequest{name,phone,email,address}` | Create customer |
| GET | `/api/customers/{id}` | - | Get customer |
| GET | `/api/customers?page=&size=&sortBy=&sortDir=` | - | List customers (paginated) |
| GET | `/api/customers/province/{province}` | - | Filter by province (list) |
| GET | `/api/customers/province/{province}/paginated` | - | Filter by province (paginated) |
| GET | `/api/customers/district/{district}` | - | Filter by district |
| GET | `/api/customers/sector/{sector}` | - | Filter by sector |
| GET | `/api/customers/cell/{cell}` | - | Filter by cell |
| GET | `/api/customers/village/{village}` | - | Filter by village |
| PUT | `/api/customers/{id}` | `CustomerRequest` | Update customer |
| DELETE | `/api/customers/{id}` | - | Delete customer (cascade deletes addresses) |

**Validation:** phone unique

### 6.4 Address Management
| Method | Endpoint | Request Body | Description |
|--------|----------|--------------|-------------|
| POST | `/api/addresses` | `AddressRequest{customerId,province,city,district,streetAddress,postalCode,isDefault}` | Add address |
| GET | `/api/addresses/customer/{customerId}` | - | Addresses by customer |
| GET | `/api/addresses/province/{province}` | - | Addresses by province |
| PUT | `/api/addresses/{id}` | `AddressRequest` | Update address |
| DELETE | `/api/addresses/{id}` | - | Delete address |

### 6.5 Menu Management
| Method | Endpoint | Request Body | Role | Description |
|--------|----------|--------------|------|-------------|
| POST | `/api/menu-items` | `MenuItemRequest{name,description,price,category,isAvailable,preparationTime}` | MANAGER | Create item |
| GET | `/api/menu-items/{id}` | - | All | Get item |
| GET | `/api/menu-items?page=&size=&sortBy=&sortDir=` | - | All | List items |
| GET | `/api/menu-items/category/{category}` | - | All | Filter by category |
| PUT | `/api/menu-items/{id}` | `MenuItemRequest` | MANAGER | Update item |
| DELETE | `/api/menu-items/{id}` | - | MANAGER | Delete item |
| POST | `/api/menu-items/meal-deals` | `MealDealRequest{name,description,dealPrice,menuItemIds[]}` | MANAGER | Create deal |
| GET | `/api/menu-items/meal-deals/{id}` | - | All | Get deal |
| GET | `/api/menu-items/meal-deals?page=&size=&sortBy=&sortDir=` | - | All | List deals |

### 6.6 Order Processing
| Method | Endpoint | Request Body | Header | Role | Description |
|--------|----------|--------------|--------|------|-------------|
| POST | `/api/orders` | `OrderRequest{customerId,tableNumber,paymentMethod,items:[{menuItemId,quantity,specialInstructions}]}` | X-User-Id | WAITER/MANAGER | Create order |
| GET | `/api/orders/{id}` | - | - | All | Get order |
| GET | `/api/orders?page=&size=&sortBy=&sortDir=` | - | - | All | List orders |
| GET | `/api/orders/waiter/{waiterId}` | - | - | All | Orders by waiter |
| PUT | `/api/orders/{id}/status?status=` | - | - | WAITER/MANAGER | Update status |
| PATCH | `/api/orders/{id}/payment-status?paymentStatus=` | - | - | WAITER/MANAGER | Update payment status |

**OrderStatus flow:** PENDING → CONFIRMED → PREPARING → READY → DELIVERED/SERVED → PAID; CANCELLED  
**PaymentMethod:** CASH, CARD, MOBILE  
**PaymentStatus:** PENDING, PAID

### 6.7 Receipt Generation
| Method | Endpoint | Request Body | Header | Role | Description |
|--------|----------|--------------|--------|------|-------------|
| POST | `/api/receipts/order/{orderId}` | - | X-User-Id | CASHIER/MANAGER | Generate receipt (PDF) |
| GET | `/api/receipts/order/{orderId}` | - | - | All | Get receipt by order |
| GET | `/api/receipts/{receiptId}/download` | - | - | All | Download receipt PDF |

**Rules:** receipt only if order paymentStatus=PAID; one receipt per order (existsBy check); VAT=18%

---

## 7. BUSINESS RULES & VALIDATION (Test These)

### 7.1 User Service
- [] Username must be unique → `BadRequestException("Username already exists")`
- [ ] Email must be unique (if provided) → `BadRequestException("Email already exists")`
- [ ] Inactive user cannot login → `BadRequestException("User account is inactive")`
- [ ] Wrong credentials → `BadRequestException("Invalid username or password")`
- [ ] Update with existing username (different from current) → error
- [ ] Delete non-existent user → `ResourceNotFoundException`

### 7.2 Order Service
- [ ] Customer must exist → `ResourceNotFoundException("Customer not found")`
- [ ] Waiter must exist → `ResourceNotFoundException("Waiter not found")`
- [ ] Waiter role check: only WAITER or MANAGER can create orders → `BadRequestException`
- [ ] Menu item must exist → `ResourceNotFoundException("Menu item not found")`
- [ ] Unavailable menu item → `BadRequestException("... is not available")`
- [ ] Total amount = Σ(quantity × unit_price)
- [ ] Order number auto-generated: `ORD-<timestamp>`
- [ ] Default status: PENDING, paymentStatus: PENDING

### 7.3 Receipt Service
- [ ] Receipt already exists for order → `BadRequestException("Receipt already exists for this order")`
- [ ] Order must exist → `ResourceNotFoundException("Order not found")`
- [ ] Cashier must exist → `ResourceNotFoundException("Cashier not found")`
- [ ] Cashier role check: only CASHIER or MANAGER → `BadRequestException`
- [ ] Order must be PAID → `BadRequestException("Order must be paid before generating receipt")`
- [ ] Tax amount = total × 0.18 (18% VAT)
- [ ] Discount default = 0
- [ ] Grand total = total + tax − discount
- [ ] Receipt number format: `RCP-<yyyyMMdd>-<timestamp%10000>`
- [ ] PDF generated and stored; download returns bytes

### 7.4 Customer Service
- [ ] Phone must be unique → constraint/validation error
- [ ] Delete customer cascades to addresses
- [ ] Province/district/sector/cell/village filters return correct subsets

### 7.5 Menu Service
- [ ] Unavailable items cannot be ordered
- [ ] Meal deal many-to-many with menu items via join table

### 7.6 General
- [ ] Pagination: page/size defaults (0/10); metadata totalPages/totalElements
- [ ] Sorting: sortBy/sortDir (asc/desc)
- [ ] Global exception handler: ResourceNotFoundException → 404; BadRequestException → 400; validation → 400; generic → 500

---

## 8. TEST STRATEGY

### Test Types
| Type | Tool | Scope |
|------|------|-------|
| Unit | JUnit 5 + Mockito | Service layer with mocked repositories |
| Integration | Spring Boot Test + TestRestTemplate / MockMvc | Controller → Service → Repository (H2) |
| Security | @WithMockUser / custom auth | Role-based access per endpoint |
| Validation | @Valid + constraint violations | DTO validation (blank, unique, format) |
| Contract | Response schema validation | ApiResponse wrapper, status codes |

### Recommended Test Class Structure
```
src/test/java/com/restaurant/
├── controller/
│   ├── UserControllerTest.java
│   ├── CustomerControllerTest.java
│   ├── MenuControllerTest.java
│   ├── OrderControllerTest.java
│   ├── ReceiptControllerTest.java
│   └── AddressControllerTest.java
├── service/
│   ├── UserServiceTest.java
│   ├── OrderReceiptServiceTest.java
│   ├── CustomerServiceTest.java
│   └── MenuServiceTest.java
├── security/
│   ├── JwtAuthFilterTest.java
│   └── SecurityConfigTest.java
├── repository/
│   └── *.RepositoryTest.java (@DataJpaTest)
└── exception/
    └── GlobalExceptionHandlerTest.java
```

### Test Data Setup Pattern
Use `@Sql` scripts or `DataSeeder` to load:
- 3 users (manager, waiter, cashier)
- 3+ customers with addresses across provinces
- 5+ menu items (mixed available/unavailable, categories)
- 1+ meal deals with linked menu items
- Orders in various statuses (PENDING, PAID, etc.)

---

## 9. TEST SCENARIOS BY MODULE

### 9.1 Authentication & Security
| ID | Scenario | Input | Expected |
|----|----------|-------|----------|
| SEC-01 | Valid login | correct username/password | 200 + token |
| SEC-02 | Invalid password | correct username/wrong password | 400 |
| SEC-03 | Inactive user login | inactive account | 400 |
| SEC-04 | Manager access user endpoint | manager token + GET /api/users | 200 |
| SEC-05 | Waiter access user endpoint | waiter token + GET /api/users | 403 |
| SEC-06 | Cashier create menu item | cashier token + POST /api/menu-items | 403 |
| SEC-07 | Manager create menu item | manager token + POST | 201 |
| SEC-08 | Waiter create order | waiter token + X-User-Id=waiter | 201 |
| SEC-09 | Cashier create order | cashier token + X-User-Id=cashier | 400 |
| SEC-10 | Cashier generate receipt | cashier token + X-User-Id=cashier + PAID order | 201 |
| SEC-11 | Waiter generate receipt | waiter token + X-User-Id=waiter | 400 |

### 9.2 User Management
| ID | Scenario | Input | Expected |
|----|----------|-------|----------|
| USR-01 | Create valid user | unique username/email | 201 |
| USR-02 | Duplicate username | existing username | 400 |
| USR-03 | Duplicate email | existing email | 400 |
| USR-04 | Get non-existent user | invalid id | 404 |
| USR-05 | List users pagination | page=0,size=10 | 200 + metadata |
| USR-06 | List users sorting | sortBy=fullName,sortDir=asc | 200 + sorted |
| USR-07 | Update user | valid payload | 200 |
| USR-08 | Update to existing username | different id, existing username | 400 |
| USR-09 | Delete user | valid id | 204 |
| USR-10 | Delete non-existent user | invalid id | 404 |

### 9.3 Customer Management
| ID | Scenario | Input | Expected |
|----|----------|-------|----------|
| CUS-01 | Create customer | valid payload | 201 |
| CUS-02 | Duplicate phone | existing phone | 400 |
| CUS-03 | Get customer | valid id | 200 |
| CUS-04 | Filter by province | province=Kigali | 200 + only Kigali |
| CUS-05 | Filter by province paginated | province + page/size | 200 + metadata |
| CUS-06 | Filter by district/sector/cell/village | each level | 200 + correct subset |
| CUS-07 | Update customer | valid payload | 200 |
| CUS-08 | Delete customer | valid id | 204 (addresses cascade deleted) |
| CUS-09 | Delete non-existent | invalid id | 404 |

### 9.4 Address Management
| ID | Scenario | Input | Expected |
|----|----------|-------|----------|
| ADR-01 | Create address | valid customerId + fields | 201 |
| ADR-02 | Get addresses by customer | customerId | 200 + list |
| ADR-03 | Get addresses by province | province | 200 + list |
| ADR-04 | Update address | valid payload | 200 |
| ADR-05 | Delete address | valid id | 204 |
| ADR-06 | Address for non-existent customer | invalid customerId | 404 |

### 9.5 Menu Management
| ID | Scenario | Input | Expected |
|----|----------|-------|----------|
| MNU-01 | Create menu item | valid payload | 201 |
| MNU-02 | Get menu item | valid id | 200 |
| MNU-03 | List menu items paginated | page/size | 200 + metadata |
| MNU-04 | Sort by price | sortBy=price,sortDir=asc | 200 + ascending |
| MNU-05 | Filter by category | category=Main Course | 200 + subset |
| MNU-06 | Update menu item | valid payload (price/availability) | 200 |
| MNU-07 | Delete menu item | valid id | 204 |
| MNU-08 | Create meal deal | name + dealPrice + menuItemIds | 201 |
| MNU-09 | List meal deals | page/size | 200 + metadata |

### 9.6 Order Processing
| ID | Scenario | Input | Expected |
|----|----------|-------|----------|
| ORD-01 | Create order | valid items, waiter header | 201 + total calculated |
| ORD-02 | Order with unavailable item | item not available | 400 |
| ORD-03 | Order non-existent customer | invalid customerId | 404 |
| ORD-04 | Order non-existent menu item | invalid menuItemId | 404 |
| ORD-05 | Get order | valid id | 200 + items |
| ORD-06 | List orders paginated | page/size | 200 + metadata |
| ORD-07 | Orders by waiter | waiterId | 200 + subset |
| ORD-08 | Update status PENDING→CONFIRMED | status=CONFIRMED | 200 |
| ORD-09 | Update status invalid transition | any to any | 200 (no enforcement) |
| ORD-10 | Update payment status PENDING→PAID | paymentStatus=PAID | 200 |

### 9.7 Receipt Generation
| ID | Scenario | Input | Expected |
|----|----------|-------|----------|
| RCP-01 | Generate receipt | PAID order + cashier header | 201 + PDF path |
| RCP-02 | Duplicate receipt | same order again | 400 |
| RCP-03 | Receipt for unpaid order | PENDING payment + cashier | 400 |
| RCP-04 | Receipt non-existent order | invalid orderId | 404 |
| RCP-05 | Receipt by waiter role | waiter header | 400 |
| RCP-06 | Get receipt by order | valid orderId | 200 |
| RCP-07 | Download receipt PDF | valid receiptId | 200 + application/pdf bytes |
| RCP-08 | Download non-existent receipt | invalid receiptId | 404 |
| RCP-09 | VAT calculation | 18% of total | taxAmount correct |
| RCP-10 | Grand total | total + tax − discount | correct |

---

## 10. TEST DATA REQUIREMENTS

### Seed Data (minimum for full coverage)

**Users:**
1. manager / password / MANAGER / active
2. waiter / password / WAITER / active
3. cashier / password / CASHIER / active
4. inactive_user / password / WAITER / inactive

**Customers:**
1. Patrick Habimana, +250788000001, Kigali address
2. Claudine Uwera, +250788000002, Eastern province
3. Samuel Niyonzima, +250788000003, Western province

**Menu Items:**
1. Isombe, 3500 RWF, Main Course, available
2. Brochettes, 5000 RWF, Main Course, available
3. Ugali, 2000 RWF, Side, available
4. Ikivuguto, 1000 RWF, Drink, available
5. Unavailable Dish, 9999 RWF, Main Course, NOT available

**Meal Deals:**
1. Family Combo: Brochettes + Ugali + 2 drinks, 12000 RWF

**Orders:**
1. Order for customer 1, waiter 2, table 5, PENDING/PENDING
2. Order for customer 1, waiter 2, table 3, CONFIRMED/PAID (for receipt test)
3. Order with unavailable item (setup only, expect failure)

---

## 11. ERROR HANDLING & EXPECTED RESPONSES

### Exception Mappings (`GlobalExceptionHandler`)

| Exception | HTTP Status | Response |
|-----------|-------------|----------|
| `ResourceNotFoundException` | 404 | `{ success:false, message:"...", error:"RESOURCE_NOT_FOUND" }` |
| `BadRequestException` | 400 | `{ success:false, message:"...", error:"BAD_REQUEST" }` |
| `MethodArgumentNotValidException` | 400 | field errors list |
| `MissingServletRequestParameterException` | 400 | parameter error |
| `HttpMessageNotReadableException` | 400 | malformed JSON |
| `NoHandlerFoundException` | 404 | not found |
| Generic `Exception` | 500 | internal server error |

### Common Response Envelope
```json
{
  "success": true,
  "message": "Operation successful",
  "data": { ... },
  "timestamp": "2026-11-24T..."
}
```

### Assertable Status Codes per Endpoint Group
- POST create: 201 (success), 400 (validation/business), 403 (role), 404 (missing FK)
- GET by id: 200, 404
- GET list: 200 (with page metadata)
- PUT/PATCH update: 200, 400, 404, 403
- DELETE: 204, 404, 403

---

## 12. TEST ENVIRONMENT SETUP

### Prerequisites
- Java 17+ (pom) / 25 (README)
- Maven 3.8+
- PostgreSQL 12+ (integration against real DB) OR H2 (unit/integration tests)

### application.properties (test profile)
```properties
spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.show-sql=true
spring.sql.init.mode=always
```

### Run Tests
```bash
cd Restaurant-Management-System
mvn test                      # all tests
mvn test -Dtest=UserControllerTest  # single class
mvn verify                    # tests + package
```

### Generate Coverage (if plugin configured)
```bash
mvn jacoco:report
```

---

## 13. TEST COVERAGE CHECKLIST

### By Layer
- [ ] Controllers: all endpoints return correct status + body shape
- [ ] Services: business rules + exception branches
- [ ] Repositories: custom queries (province, pagination, existsBy)
- [ ] Security: role matrix for every endpoint
- [ ] Validation: @Valid constraints, unique fields, blank/null
- [ ] Exception handler: all exception types → correct status
- [ ] PDF receipt: generation, download, bytes returned
- [ ] Pagination/sorting: page/size/sort params honored

### By Module (coverage %)
| Module | Endpoints | Security Tests | Business Rule Tests | Validation Tests |
|--------|-----------|----------------|---------------------|------------------|
| Auth/Login | 1 | 3 | 2 | 1 |
| Users | 5 | 4 | 5 | 3 |
| Customers | 10 | 3 | 5 | 2 |
| Addresses | 5 | 2 | 3 | 1 |
| Menu Items | 7 | 4 | 4 | 2 |
| Meal Deals | 3 | 2 | 2 | 1 |
| Orders | 6 | 4 | 6 | 3 |
| Receipts | 3 | 4 | 6 | 2 |
| **Total** | **40+** | **30+** | **37+** | **17+** |

### Priority Order (run first)
1. P1: Authentication + security role matrix (blocks all other tests)
2. P1: CRUD create/read for each entity
3. P1: Order creation + receipt generation (core business flow)
4. P2: Pagination, sorting, province filtering
5. P2: Validation + exception handling
6. P3: Delete/cascade, meal deals, dashboard/analytics

---

## CONCLUSION

This Restaurant Management System exposes **40+ REST endpoints** across 8 controllers, backed by **11 database tables + 1 join table**, with **JWT role-based security** (MANAGER/WAITER/CASHIER). Use the test scenarios and coverage checklist above to build a complete test plan: automate authentication/security first, then core CRUD, then the order→payment→receipt business flow, and finally edge cases (validation, pagination, cascade deletes, duplicate receipts).

**Project Status:** ✅ Complete  
**Student:** 26229 | **Course:** Web Technology | **Assessment:** Mid-Exam Project
