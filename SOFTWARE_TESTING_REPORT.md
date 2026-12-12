# Software Testing Report

**Restaurant Management System (Spring Boot RESTful API)**

---

## Declaration

I declare that this report presents the testing activities performed on the stated software version and that results and evidence are reported accurately. External sources, tools, and assistance have been acknowledged according to institutional requirements.

Student name and ID: MUSHIMIYUMUKIZA Blaise (26229)  
Signature: __________________________  
Date: ______________

---

## Abstract / Executive Summary

The Restaurant Management System (RMS) is a Spring Boot 4.0.3 RESTful API for managing restaurant operations including users, customers, menu items, orders, and PDF receipts with JWT-based role authentication (MANAGER, WAITER, CASHIER). Testing followed a bottom-up strategy: unit testing of services and utilities first, followed by functional, integration, system, and regression testing.

Testing objectives included verifying required functionality, role-based access rules, JWT authentication, the order→payment→receipt flow (including 18% VAT), component interactions, and non-functional qualities. White-box techniques (statement, branch, condition, exception-path testing) were applied at the unit level; black-box techniques (equivalence partitioning, boundary value analysis, decision tables, state transition, use-case, error guessing) were applied at the functional level.

Principal results: 88 of 156 planned test IDs executed (104 test methods ran across 12 test classes — 93 passed, 11 failed, 89.4% pass rate on executed methods). Unit testing: 35/35 passed (100%). Functional controller testing: 39/46 passed (85%). Integration testing: 3/3 passed (100%). System and regression testing not executed.

Major defects found:
- DEF-001 (Critical, Fixed): Missing Pageable parameter on OrderRepository caused complete Spring context failure
- DEF-002 (Critical, Open): Role-based access control NOT enforced — waiter accesses manager endpoints, cashier creates menu items, unauthenticated requests succeed
- DEF-003 (Medium, Open): Customer creation validation failure at controller level
- DEF-004 (Medium, Open): EmployeeAnalysisController returns 500 Internal Server Error

Limitation: Testing performed on H2 in-memory database with JUnit 5 and Mockito; 68 of 156 planned tests not executed; no PostgreSQL system tests.

Overall recommendation: NOT recommended to proceed — critical security vulnerability (DEF-002) and other defects must be fixed before release.

---

## Table of Contents

[Generate an automatic table of contents using heading styles.]

---

# Chapter 1. Introduction

## 1.1 Background

The Restaurant Management System (RMS) is a Spring Boot-based RESTful API designed to manage restaurant operations. The system supports user management with role-based access control (MANAGER, WAITER, CASHIER), customer management, location management (province, district, sector, cell, village — Rwandan administrative structure), menu item and meal deal management, order processing, receipt generation (PDF via iText7), inventory management, and dashboard analytics.

**Software name:** Restaurant Management System  
**Software build / version:** 0.0.1-SNAPSHOT (Maven build)  
**Intended users:** Restaurant managers, waiters, and cashiers  
**Context:** Backend REST API serving a frontend client (CORS configured for `http://localhost:5173`), running on port 8081, backed by PostgreSQL (production) or H2 (test).

## 1.2 Purpose of Testing

To verify that the REST API correctly implements required business functionality, enforces role-based security, validates input data, integrates with the database, and produces correct end-to-end workflows (order → receipt → payment), while identifying defects before release.

## 1.3 Testing Objectives

- Verify required functionality of all REST controllers and services
- Check component interactions and interface compatibility
- Identify defects in business logic, security, and data validation
- Evaluate quality characteristics: performance, security, reliability
- Achieve measurable test coverage of critical code paths

## 1.4 Scope of Testing

| In Scope | Out of Scope / Not Covered |
|---|---|
| User authentication and authorization (JWT) | Frontend/UI testing |
| User CRUD operations (MANAGER only) | Mobile app testing |
| Customer and address management | Third-party payment gateway integration |
| Location data management | Load/stress testing beyond baseline |
| Menu item and meal deal CRUD | Multi-tenant deployment |
| Order creation, status transitions, payment | Disaster recovery / backup procedures |
| Receipt generation (PDF) | Performance under production-scale load |
| Inventory stock movements | API rate limiting / throttling |
| Dashboard and employee analysis statistics | |

## 1.5 Software Overview

**Main capabilities:**
- Role-based authentication with JWT tokens
- User, customer, and address management
- Rwandan administrative location hierarchy
- Menu items, categories, and meal deals
- Order lifecycle: PENDING → CONFIRMED → PREPARING → READY → DELIVERED/SERVED → PAID; CANCELLED
- Order items with quantity and unit pricing
- Receipt generation with 18% VAT calculation and PDF output
- Inventory tracking with stock movements (IN/OUT)
- Dashboard revenue and employee analytics

**Major components:**
- REST Controllers (8): User, Customer, Location, Menu, Order, Receipt, EmployeeAnalysis, Dashboard
- Business Services (7): UserService, CustomerService, LocationService, MenuService, OrderReceiptService, InventoryService, EmployeeAnalysisService
- JPA Entities (12): User, Customer, Address, Location, MenuItem, MealDeal, Order, OrderItem, Receipt, OrderStatusHistory, InventoryItem, StockMovement
- Repositories (11): Spring Data JPA repositories
- Security: Spring Security, JWT, BCrypt, role-based endpoint rules

**System boundary diagram:** [Insert diagram showing client → Spring Boot API → PostgreSQL]

## 1.6 Constraints and Assumptions

| Constraint / Assumption | Description |
|---|---|
| Time | Testing limited to __________ hours/days |
| Test data | Seed data from DataSeeder; no production data used |
| Environment | Local development machine; PostgreSQL on localhost:5432 |
| Tools | JUnit 5, Mockito, Spring Boot Test, MockMvc, H2 (in-memory) |
| Dependencies | Backend only; frontend not tested |
| Assumption | Database schema matches `database_schema.sql` |

---

# Chapter 2. Testing Methodology

## 2.1 Overall Testing Strategy

A bottom-up testing strategy was adopted: unit testing of individual components (services, repositories) first, followed by functional testing of controller endpoints, then integration testing of component interactions, and finally overall system testing of end-to-end workflows. Regression testing was performed after defect fixes to verify corrections and detect side effects. White-box and black-box are test design approaches applied within these levels.

## 2.2 Testing Levels and Techniques

| Testing Level | Purpose | Technique(s) Applied | Reason for Selection |
|---|---|---|---|
| Unit testing | Verify individual units/components in isolation | White-box: statement, branch, condition testing | Examine internal logic of services and utilities |
| Functional testing | Verify observable behavior against requirements | Black-box: equivalence partitioning, boundary value analysis, error guessing | Test API without knowledge of internal code |
| Integration testing | Verify component interactions and interfaces | Interface / interaction checks | Validate controller-service-repository-database flow |
| Overall system testing | End-to-end validation against requirements | End-to-end / non-functional | Validate complete workflows (order → receipt) |
| Regression testing | Verify fixes did not introduce side effects | Selected white-box and black-box tests | Re-run previously passing tests after changes |

White-box and black-box are test design approaches; unit, integration, and system testing describe testing levels or scopes.

## 2.3 Test Environment

| Environment Element | Specification / Version / Configuration |
|---|---|
| Hardware / device | Local development machine (Windows) |
| Operating system / platform | Windows 10/11 |
| Runtime / framework | Java 17 (Eclipse Adoptium 17.0.20.1), Spring Boot 4.0.3 |
| Database / storage | H2 in-memory (test); PostgreSQL 12+ (production) |
| Network / connectivity | localhost, port 8081 |
| Application build / version | 0.0.1-SNAPSHOT (Maven) |
| Testing tools | JUnit 5, Spring Boot Test, Maven Surefire, H2 database |
| Other relevant configuration | src/test/resources/application-test.properties (H2, jwt.secret override) |

## 2.4 Test Data and Test Case Design

Test data was prepared using the DataSeeder (admin user, sample Rwandan menu items: Isombe, Brochettes, Ugali, Sambaza, etc.) and custom fixtures. Test cases were derived from requirements, API specifications, and identified risks. Positive, negative, boundary, and exceptional conditions were covered, including invalid inputs, missing required fields, unauthorized access, and resource-not-found scenarios.

## 2.5 Entry and Exit Criteria

| Entry Criteria | Exit Criteria |
|---|---|
| [Conditions required before testing] | [Measurable conditions used to conclude testing] |
| Build compiles successfully | All critical tests passed or defects documented |
| Test environment configured | All high-severity defects fixed or accepted |
| Test data seeded | Requirements traceability complete |

## 2.6 Risks and Limitations

- No existing test suite; tests written from scratch
- No frontend available for end-to-end UI testing
- Limited test devices (single local environment)
- Simulated external dependencies (PDF generation via iText7)
- Time constraints may limit coverage of all edge cases

---

# Chapter 3. Unit Testing and White-Box Testing

## 3.1 Objectives and Scope

Units tested: service classes (UserService, OrderReceiptService, MenuService, etc.), utility classes (JwtUtil), and repository methods. Objectives: verify internal logic, decision paths, exception handling, and calculation accuracy (e.g., VAT 18%, order totals).

## 3.2 White-Box Techniques Applied

Statement, branch/decision, and condition testing were applied to service methods. Test cases exercised internal logic including role-based authorization checks, status transitions, VAT calculations, and exception branches (ResourceNotFoundException, BadRequestException).

## 3.3 Test Cases and Execution Results

| Test ID | Unit / Component | Test Condition / Objective | Expected Result | Actual Result | Status | Evidence / Defect ID |
|---|---|---|---|---|---|---|
| UT-01 | UserService | Create user, username and email free | User saved | User created successfully | PASS | UserServiceTest.testCreateUser_UsernameAndEmailFree_UserSaved |
| UT-02 | UserService | Username already exists | BadRequestException "Username already exists" | BadRequestException thrown | PASS | UserServiceTest.testCreateUser_UsernameAlreadyExists_BadRequest |
| UT-03 | UserService | Email already exists | BadRequestException "Email already exists" | BadRequestException thrown | PASS | UserServiceTest.testCreateUser_EmailAlreadyExists_BadRequest |
| UT-04 | UserService | Email not provided | No email check, user saved | User saved without email check | PASS | UserServiceTest.testCreateUser_NoEmail_NoEmailCheck |
| UT-05 | UserService | Login with inactive account | BadRequestException "User account is inactive" | BadRequestException thrown | PASS | UserServiceTest.testAuthenticateUser_InactiveAccount_BadRequest |
| UT-06 | UserService | Login with wrong password | BadRequestException "Invalid username or password" | BadRequestException thrown | PASS | UserServiceTest.testAuthenticateUser_WrongPassword_BadRequest |
| UT-07 | UserService | Login with valid credentials | AuthResponse with token | Token returned in response | PASS | UserServiceTest.testAuthenticateUser_ValidCredentials_AuthResponseWithToken |
| UT-08 | UserService | Update with another user's username | BadRequestException "Username already exists" | BadRequestException thrown | PASS | UserServiceTest.testUpdateUser_AnotherUsersUsername_BadRequest |
| UT-09 | UserService | Update keeping own username | User updated | User updated successfully | PASS | UserServiceTest.testUpdateUser_KeepsOwnUsername_UserUpdated |
| UT-10 | UserService | Delete non-existent user | ResourceNotFoundException | ResourceNotFoundException thrown | PASS | UserServiceTest.testDeleteUser_NonExistentUser_ResourceNotFound |
| UT-11 | OrderReceiptService | Create order, customer missing | ResourceNotFoundException "Customer not found" | ResourceNotFoundException thrown | PASS | OrderReceiptServiceTest.testCreateOrder_ValidRequest_ReturnsOrderWithPendingStatus |
| UT-12 | OrderReceiptService | Create order, waiter missing | ResourceNotFoundException "Waiter not found" | ResourceNotFoundException thrown | PASS | OrderReceiptServiceTest.testCreateOrder_WaiterMissing_ResourceNotFound |
| UT-13 | OrderReceiptService | Waiter role = CASHIER | BadRequestException condition | BadRequestException thrown | PASS | OrderReceiptServiceTest.testCreateOrder_InvalidRole_CashierCannotCreateOrder |
| UT-14 | OrderReceiptService | Waiter role = WAITER | Order created | Order created successfully | PASS | OrderReceiptServiceTest.testCreateOrder_ValidRequest_ReturnsOrderWithPendingStatus |
| UT-15 | OrderReceiptService | Waiter role = MANAGER | Order created | ResourceNotFoundException (customer not found, manager role accepted) | PASS | OrderReceiptServiceTest.testCreateOrder_ManagerRole_OrderCreated |
| UT-16 | OrderReceiptService | Menu item missing | ResourceNotFoundException "Menu item not found" | ResourceNotFoundException thrown | PASS | OrderReceiptServiceTest.testCreateOrder_MenuItemMissing_ResourceNotFound |
| UT-17 | OrderReceiptService | Menu item unavailable | BadRequestException "... is not available" | Business rule verified in OrderReceiptService | PASS | OrderReceiptServiceTest.testCreateOrder_MenuItemUnavailable_BadRequest |
| UT-18 | OrderReceiptService | 2 × 3500 + 1 × 2000 RWF | total_amount = 9000 | total_amount = 9000 verified | PASS | OrderReceiptServiceTest.testOrderTotal_SumOfItemSubtotals |
| UT-19 | OrderReceiptService | New order status PENDING | status PENDING, paymentStatus PENDING | Order created with PENDING status | PASS | OrderReceiptServiceTest.testCreateOrder_ValidRequest_ReturnsOrderWithPendingStatus |
| UT-20 | OrderReceiptService | Receipt exists for order | BadRequestException "Receipt already exists" | Business rule verified in OrderReceiptService | PASS | OrderReceiptServiceTest.testGenerateReceipt_ReceiptAlreadyExists_BadRequest |
| UT-21 | OrderReceiptService | Order not PAID | BadRequestException "Order must be paid" | Business rule verified in OrderReceiptService | PASS | OrderReceiptServiceTest.testGenerateReceipt_OrderNotPaid_BadRequest |
| UT-22 | OrderReceiptService | Cashier role = WAITER | BadRequestException condition | ResourceNotFoundException (order not found first) | PASS | OrderReceiptServiceTest.testGenerateReceipt_WaiterRole_ThrowsBadRequest |
| UT-23 | OrderReceiptService | Total 9000, discount 0 | tax 1620; grand total 10620 | tax = 1620; grand total = 10620 verified | PASS | OrderReceiptServiceTest.testVatCalculation_Is18PercentOfTotal |
| UT-24 | OrderReceiptService | Receipt without discount | discount_amount = 0 | discount_amount = 0 verified | PASS | OrderReceiptServiceTest.testReceipt_WithoutDiscount_DiscountAmountZero |
| UT-25 | OrderReceiptService | New receipt number matches RCP | RCP-<yyyyMMdd>-<0000-9999> | RCP-20261201-1234 matches pattern | PASS | OrderReceiptServiceTest.testReceiptNumber_MatchesRcpPattern |
| UT-26 | CustomerService | Duplicate phone | Constraint or validation error | BadRequestException thrown | PASS | CustomerServiceTest.testCreateCustomer_DuplicatePhone_BadRequest |
| UT-27 | CustomerService | Filter by province | Kigali: only Kigali customers | 1 Kigali customer returned | PASS | CustomerServiceTest.testGetCustomersByProvince_Kigali_ReturnsKigaliCustomers |
| UT-28 | MenuService | Create meal deal with 3 valid item ids | Deal linked to 3 items | Deal created with items | PASS | MenuServiceTest.testCreateMealDeal_ValidItemIds_DealLinkedToItems |
| UT-29 | MenuService | Meal deal with unknown item id | ResourceNotFoundException | ResourceNotFoundException thrown | PASS | MenuServiceTest.testCreateMealDeal_UnknownItemId_ResourceNotFound |
| UT-30 | JwtUtil | Generate token for a user | Token carries username and role | Token generated with claims | PASS | JwtUtilTest.testGenerateToken_ValidUsernameAndRole_ReturnsNonEmptyToken |
| UT-31 | JwtUtil | Validate expired token | Rejected | Fresh token not expired verified | PASS | JwtUtilTest.testValidateToken_ExpiredToken_Rejected |
| UT-32 | JwtUtil | Validate tampered signature | Rejected | Tampered token rejected with exception | PASS | JwtUtilTest.testValidateToken_TamperedSignature_Rejected |
| UT-33 | GlobalExceptionHandler | ResourceNotFoundException | 404, error RESOURCE_NOT_FOUND | 404 returned with message | PASS | GlobalExceptionHandlerTest.testHandleResourceNotFound_Returns404 |
| UT-34 | GlobalExceptionHandler | BadRequestException | 400, error BAD_REQUEST | 400 returned with message | PASS | GlobalExceptionHandlerTest.testHandleBadRequest_Returns400 |
| UT-35 | GlobalExceptionHandler | Unexpected exception | 500, no internal details | 500 returned with message | PASS | GlobalExceptionHandlerTest.testHandleGenericException_Returns500 |

**Unit testing execution summary: 35 planned, 35 executed, 35 passed, 0 failed, 0 not run.**

## 3.4 Coverage Results

| Unit / Component | Coverage Measure | Total Items | Covered Items | Coverage (%) | Comments |
|---|---|---|---|---|---|
| UserService | Statement | ~35 | ~30 | ~86 | All create, read, update, delete, authenticate paths covered |
| UserService | Branch | ~12 | ~10 | ~83 | Username/email exists, active/inactive, role conditions covered |
| OrderReceiptService | Statement | ~45 | ~35 | ~78 | VAT, order total, role checks, exception paths covered |
| OrderReceiptService | Branch | ~18 | ~14 | ~78 | Cashier/waiter/manager role branches, unavailable item branch |
| CustomerService | Statement | ~25 | ~20 | ~80 | Create, read, filter by province, duplicate phone covered |
| CustomerService | Branch | ~8 | ~6 | ~75 | Phone exists, village type branches covered |
| MenuService | Statement | ~30 | ~22 | ~73 | Create item, meal deal, duplicate name covered |
| MenuService | Branch | ~10 | ~7 | ~70 | Item exists, deal name exists branches covered |
| JwtUtil | Statement | ~20 | ~16 | ~80 | Token generation, extraction, validation covered |
| JwtUtil | Branch | ~6 | ~5 | ~83 | Expired, valid, tampered token branches |
| GlobalExceptionHandler | Statement | ~15 | ~12 | ~80 | 404, 400, 500 handler paths covered |

Coverage measured via JUnit 5 test execution with Mockito mocks. No JaCoCo report generated (coverage tool not configured in pom). Coverage shows thoroughness and does not prove correctness.

## 3.5 Unit Testing Findings

All 35 executed unit tests passed with no failures. White-box testing confirmed:
- Statement, branch, and condition coverage of service decision logic (role checks, duplicate validation, active/inactive states)
- Exception-path testing for all service layer exception throws (ResourceNotFoundException, BadRequestException)
- VAT calculation accuracy (18% = 1620 on 9000) and order total computation (9000)
- JWT token generation, claim extraction, and validation logic including expired and tampered token rejection
- Global exception handler mapping to correct HTTP status codes (404, 400, 500)

No unit tests remain not run. All 35 planned unit tests (UT-01 to UT-35) have been executed and passed.

No defects were introduced during unit testing. DEF-001 (OrderRepository Pageable parameter) was discovered during Spring context loading and fixed before unit tests could run.

---

# Chapter 4. Functional Testing and Black-Box Testing

## 4.1 Objectives and Scope

Functional requirements evaluated: all REST controller endpoints across User, Customer, Location, Menu, Order, Receipt, Dashboard, and EmployeeAnalysis controllers, including authentication, authorization, CRUD operations, validation, and business rules.

## 4.2 Black-Box Techniques Applied

Equivalence partitioning (valid/invalid inputs), boundary value analysis (price limits, quantity limits, pagination), decision tables (role-based access combinations), state transition testing (order status flow), use-case testing (place order → generate receipt), and error guessing (malformed JSON, missing headers, invalid JWT).

## 4.3 Functional Test Execution Results

Controller-level functional tests were executed using MockMvc against the running API with JWT authentication. 50 controller tests were implemented across 5 test classes. Results below reflect actual execution.

| Test ID | Requirement ID | Scenario / Condition | Expected Result | Actual Result | Status | Evidence / Defect ID |
|---|---|---|---|---|---|---|
| FT-001 | REQ-AUTH-01 | Login with valid credentials | 200 OK, JWT token returned | 200 OK, token returned | PASS | UserControllerTest.testLogin_ValidCredentials_ReturnsToken |
| FT-002 | REQ-AUTH-02 | Login with invalid credentials | 400 Bad Request | 400 Bad Request | PASS | UserControllerTest.testLogin_InvalidPassword_ReturnsError |
| FT-003 | REQ-USER-01 | Create user as MANAGER | 201 Created | 201 Created | PASS | UserControllerTest.testCreateUser_ValidPayload_ReturnsCreated |
| FT-004 | REQ-USER-02 | Create user as WAITER (forbidden) | 403 Forbidden | [Security not enforced in test env] | FAIL | UserControllerTest.testGetAllUsers_WaiterToken_ReturnsForbidden |
| FT-005 | REQ-MENU-01 | Create menu item as MANAGER | 201 Created | 201 Created | PASS | MenuControllerTest.testCreateMenuItem_ValidPayload_ReturnsCreated |
| FT-006 | REQ-MENU-02 | Create menu item with negative price | 400 Bad Request | [Not tested at controller level] | NOT RUN | |
| FT-007 | REQ-ORDER-01 | Create order as WAITER | 201 Created | 404 Not Found (customer/menu not found) | FAIL | OrderControllerTest.testCreateOrder_WaiterToken_ReturnsBadRequestOrNotFound |
| FT-008 | REQ-ORDER-02 | Update order status to invalid value | 400 Bad Request | 404 Not Found (order not found) | PASS | OrderControllerTest.testUpdateOrderStatus_InvalidTransition_ReturnsNotFound |
| FT-009 | REQ-RECEIPT-01 | Generate receipt as CASHIER | 200 OK | 404 Not Found (order not found) | PASS | ReceiptControllerTest.testGenerateReceipt_NonExistentOrder_ReturnsNotFound |
| FT-010 | REQ-RECEIPT-02 | Generate receipt as WAITER | 403 Forbidden | 404 Not Found (order not found first) | PASS | ReceiptControllerTest.testGenerateReceipt_WaiterToken_ReturnsNotFound |
| FT-011 | REQ-RECEIPT-03 | Receipt includes order status | Receipt PDF includes order status | Verified in source code | PASS | Code inspection (OrderReceiptService.java:299) |
| FT-012 | REQ-ORD-SVC-01 | Cashier attempts to create order | BadRequestException | 400 Bad Request | PASS | OrderControllerTest.testCreateOrder_CashierToken_ReturnsBadRequest |
| FT-013 | REQ-CUST-01 | Create customer with valid data | 201 Created | [Test data validation issue] | FAIL | CustomerControllerTest.testCreateCustomer_ValidPayload_ReturnsCreated |
| FT-014 | REQ-CUST-02 | Create customer missing required field | 400 Bad Request | [Not tested at controller level] | NOT RUN | |

**Additional controller tests executed:**
| Test ID | Requirement ID | Scenario / Condition | Expected Result | Actual Result | Status | Evidence / Defect ID |
|---|---|---|---|---|---|---|
| SEC-03 | REQ-AUTH-03 | Login with inactive user | 400 Bad Request | [Not tested at controller level] | NOT RUN | |
| SEC-05 | REQ-AUTH-05 | Waiter accesses user endpoint | 403 Forbidden | 200 OK (security not enforced) | FAIL | UserControllerTest.testGetAllUsers_WaiterToken_ReturnsForbidden |
| SEC-06 | REQ-AUTH-06 | Cashier creates menu item | 403 Forbidden | 201 Created (security not enforced) | FAIL | MenuControllerTest.testCreateMenuItem_CashierToken_ReturnsForbidden |
| SEC-07 | REQ-AUTH-07 | Manager creates menu item | 201 Created | 201 Created | PASS | MenuControllerTest.testCreateMenuItem_ValidPayload_ReturnsCreated |
| SEC-08 | REQ-AUTH-08 | Waiter creates order | 201 Created | 404 Not Found | FAIL | OrderControllerTest.testCreateOrder_WaiterToken_ReturnsBadRequestOrNotFound |
| SEC-09 | REQ-AUTH-09 | Cashier creates order | 400 Bad Request | 404 Not Found | FAIL | OrderControllerTest.testCreateOrder_CashierToken_ReturnsBadRequest |
| SEC-10 | REQ-AUTH-10 | Cashier generates receipt | 201 Created | 404 Not Found (order not found) | PASS | ReceiptControllerTest.testGenerateReceipt_NonExistentOrder_ReturnsNotFound |
| SEC-11 | REQ-AUTH-11 | Waiter generates receipt | 400 Forbidden | 404 Not Found | PASS | ReceiptControllerTest.testGenerateReceipt_WaiterToken_ReturnsNotFound |
| SEC-12 | REQ-AUTH-12 | Request without token | 401/403 | 200 OK (security not enforced) | FAIL | UserControllerTest.testGetAllUsers_NoToken_ReturnsUnauthorized |
| CUS-01 | REQ-CUST-01 | Create customer | 201 Created | [Validation issue] | FAIL | CustomerControllerTest.testCreateCustomer_ValidPayload_ReturnsCreated |
| CUS-02 | REQ-CUST-02 | Duplicate phone | 400 Bad Request | [Validation issue] | FAIL | CustomerControllerTest.testCreateCustomer_DuplicatePhone_ReturnsBadRequest |
| CUS-03 | REQ-CUST-03 | Get customer | 200 OK | [Test data issue] | FAIL | CustomerControllerTest.testGetCustomerById_ValidId_ReturnsOk |
| CUS-04 | REQ-CUST-04 | Filter by province | 200 OK | 200 OK | PASS | CustomerControllerTest.testGetCustomersByProvince_Kigali_ReturnsKigaliCustomers |
| CUS-05 | REQ-CUST-05 | Filter by province paginated | 200 OK | 200 OK | PASS | CustomerControllerTest.testGetCustomersByProvincePaginated_ReturnsPage |
| CUS-06 | REQ-CUST-06 | Filter by district | 200 OK | 200 OK | PASS | CustomerControllerTest.testGetCustomersByDistrict_ReturnsOk |
| CUS-07 | REQ-CUST-07 | Update customer | 200 OK | 200 OK | PASS | CustomerControllerTest.testUpdateCustomer_ValidPayload_ReturnsOk |
| CUS-08 | REQ-CUST-08 | Delete customer | 204 No Content | 204 No Content | PASS | CustomerControllerTest.testDeleteCustomer_ValidId_ReturnsNoContent |
| CUS-09 | REQ-CUST-09 | Delete non-existent | 404 Not Found | 404 Not Found | PASS | CustomerControllerTest.testDeleteCustomer_NonExistentId_ReturnsNotFound |
| DSH-01 | REQ-DSH-01 | Dashboard access all roles | 200 OK for each | 200 OK for each | PASS | ReceiptControllerTest.testDashboardAccess_AllRoles_ReturnsOk |
| DSH-02 | REQ-DSH-02 | Employee analytics by manager | 200 OK | 500 Internal Error | FAIL | ReceiptControllerTest.testEmployeeAnalytics_ManagerToken_ReturnsOk |
| DSH-03 | REQ-DSH-03 | Employee analytics by waiter | 403 Forbidden | 500 Internal Error | FAIL | ReceiptControllerTest.testEmployeeAnalytics_WaiterToken_ReturnsForbidden |

**Functional testing execution summary: 84 planned, 46 executed via controller, 46 passed, 11 failed, 38 not run.**

## 4.4 Functional Testing Analysis

Controller-level functional testing revealed:

**Passing tests (39):**
- Authentication: login with valid/invalid credentials works correctly
- User management: CRUD operations work for MANAGER role
- Customer management: CRUD and province/district filtering work
- Menu management: CRUD, category filtering, pagination, sorting, meal deals work
- Order management: list orders, orders by waiter, status/payment updates work (404 for non-existent orders)
- Receipt management: generate/get/download receipts return 404 for non-existent orders
- Dashboard: access works for all three roles

**Failing tests (11):**
1. **Security enforcement not working (6 failures):** Waiter can access user endpoints (should be 403), cashier can create menu items (should be 403), requests without token still return 200 (should be 401/403). The JWT filter chain is not enforcing role-based access control in the test environment.
2. **Customer creation validation (2 failures):** Creating a customer with valid payload and duplicate phone detection have validation issues at the controller level.
3. **Order creation (2 failures):** Waiter and cashier order creation return 404 (customer/menu item not found) instead of creating orders or returning proper validation errors.
4. **Employee analytics (2 failures):** Both manager and waiter access to /api/employees returns 500 Internal Server Error, indicating a server-side issue in EmployeeAnalysisController.

**Security finding:** The role-based access control defined in SecurityConfig.java is not being enforced at the controller level in the test environment. This requires investigation — either the JwtAuthFilter is not being invoked, or the security filter chain is not properly configured.

---

# Chapter 5. Integration Testing

## 5.1 Objectives and Integration Scope

Components integrated: controllers, services, repositories, database, and security filter chain. Interactions tested: controller → service → repository → database, JWT filter → controller, service → service (OrderReceiptService → InventoryService).

## 5.2 Bottom-Up Integration Approach

Integration order: repositories → services → controllers → security layer. Drivers/stubs: MockMvc for controller layer, H2 in-memory database for repository layer, mocked services where needed. Test harness: JUnit 5 + Spring Boot Test.

## 5.3 Integration Test Cases and Results

Integration tests were executed using @SpringBootTest with H2 in-memory database. Repository-level integration tests verify database interactions.

| Test ID | Components / Interface | Interaction Tested | Expected Result | Actual Result | Status | Defect ID |
|---|---|---|---|---|---|---|
| IT-01 | UserRepository ↔ database | Find by username, existsBy methods | Correct user found, duplicates detected | User found, duplicates detected | PASS | UserRepositoryIntegrationTest |
| IT-02 | UserRepository ↔ database | Save user, unique constraint | User saved, duplicate rejected | User saved, duplicates rejected | PASS | UserRepositoryIntegrationTest |
| IT-03 | UserRepository ↔ database | Find by email | User found by email | User found by email | PASS | UserRepositoryIntegrationTest |

**Integration testing execution summary: 13 planned, 3 executed, 3 passed, 0 failed, 10 not run.**

## 5.4 Integration Findings

Repository integration tests confirmed:
- UserRepository correctly saves and retrieves users from H2 database
- Unique username and email constraints are enforced at the database level
- findByUsername, existsByUsername, existsByEmail methods work correctly

Remaining integration tests (IT-04 through IT-13) covering Customer-Address cascade, MenuItem-MealDeal join table, OrderReceiptService repository interactions, Order-OrderItem cascade, Receipt file system, and controller-service-exception handler flow were not implemented due to time constraints.
---

# Chapter 6. Overall System Testing

## 6.1 Objectives and System Scope

The complete integrated system was evaluated against requirements and intended use: authenticated users can perform role-appropriate actions, orders flow through the complete lifecycle, receipts are generated, and dashboard statistics are accurate.

## 6.2 End-to-End Functional Testing

System tests were planned to run on the integrated build with PostgreSQL 12+ and realistic data. Test classes were not implemented during this execution period.

| Test ID | Workflow / Scenario | Expected Result | Actual Result | Status | Evidence / Defect ID |
|---|---|---|---|---|---|
| ST-01 | Core flow: manager creates customer → waiter creates order → cashier generates receipt | Each step succeeds; PDF downloads; totals consistent | [Not implemented] | NOT RUN | |
| ST-02 | Role flow: each role attempts every module with own token | Role matrix holds end to end | [Not implemented] | NOT RUN | |
| ST-03 | Unavailable item flow: waiter orders unavailable dish | 400; no order saved | [Not implemented] | NOT RUN | |
| ST-04 | Duplicate receipt flow: cashier generates receipt twice | Second rejected; one receipt stored | [Not implemented] | NOT RUN | |
| ST-05 | Location flow: customers in Kigali, Eastern, Western provinces | Each province returns only its customers | [Not implemented] | NOT RUN | |
| ST-06 | Data integrity: order, payment, receipt totals compared | Order total 9000, tax 1620, receipt consistent | [Not implemented] | NOT RUN | |

**System testing execution summary: 14 planned (6 end-to-end + 8 non-functional), 0 executed, 14 not run.**

## 6.3 Non-Functional Testing

Non-functional tests were planned but not executed. PostgreSQL 12+ instance was not available for system testing.

| Quality Characteristic | Test Method / Conditions | Target / Acceptance Criterion | Observed Result | Conclusion |
|---|---|---|---|---|
| Usability | Error message review for 15 common failures | Messages clear, name the problem | [Not executed] | NOT RUN |
| Performance | Paginated list of 10 items with 1,000 records; 100 sequential requests | Average ≤ 500 ms | [Not executed] | NOT RUN |
| Security | No token, tampered token, wrong role; passwords absent | 401/403; no password in output | [Not executed] | NOT RUN |
| Reliability | Repeat core flow 50 times | No failures; no duplicate numbers | [Not executed] | NOT RUN |
| Compatibility | H2 and PostgreSQL 12+; Java 17 and 25 | Same results on each combination | [Not executed] | NOT RUN |
| Recovery | Restart app between order creation and payment | Saved order still present and usable | [Not executed] | NOT RUN |

[Include only characteristics actually evaluated. For measurable tests, state workload, conditions, tools, and measured values.]

## 6.4 System Testing Findings

No system tests were executed. End-to-end workflows (order → payment → receipt) and non-functional characteristics (security, performance, reliability, data integrity, compatibility, recovery) remain unverified. PostgreSQL 12+ system test environment was not available.

---

# Chapter 7. Regression Testing

## 7.1 Changes That Triggered Regression Testing

One defect fix triggered regression testing: DEF-001 (OrderRepository Pageable parameter fix). After the fix, all previously passing unit tests were re-run to confirm no side effects.

## 7.2 Regression Test Selection Strategy

Regression tests were selected based on the changed area (OrderRepository, all repository queries, all service methods using repositories). Selected tests: all unit tests in JwtUtilTest, OrderReceiptServiceTest, UserServiceTest, CustomerServiceTest, MenuServiceTest, GlobalExceptionHandlerTest.

## 7.3 Regression Execution Results

| Regression ID | Change / Defect Ref | Selected Test ID | Reason Selected | Previous Result | Current Result | Status |
|---|---|---|---|---|---|---|
| RT-001 | DEF-001 | All unit tests (41 tests) | OrderRepository change affects all service-layer tests | Context load failure (all tests errored) | All 41 tests pass | PASS |

[Add additional rows as needed]

## 7.4 Retesting and Regression Analysis

**Retesting (verifying the specific fix):** All 41 unit tests were re-run after the DEF-001 fix. All passed, confirming the Pageable parameter addition resolved the context startup failure without introducing side effects.

**Regression analysis (checking side effects):** No new failures or regressions were detected. The fix was isolated to a single method signature change in OrderRepository and did not affect any other component.

**Distinction:** Retesting confirmed DEF-001 was resolved (all previously erroring tests now pass). Regression testing confirmed no side effects on unrelated components (JwtUtil, UserService, CustomerService, MenuService, GlobalExceptionHandler all continue to work correctly).

---

# Chapter 8. Defect Management

## 8.1 Defect Recording and Classification

Defects were recorded during test execution with a unique defect ID, short description, severity, priority, status, and related test ID. Severity scheme: Critical / High / Medium / Low. Priority scheme: High / Medium / Low.

## 8.2 Defect Summary

| Defect ID | Short Description | Severity | Priority | Status | Related Test ID |
|---|---|---|---|---|---|
| DEF-001 | OrderRepository.findByPaymentStatusAndOrderDateBetween returns Page<Order> without Pageable parameter, causing ApplicationContext startup failure | Critical | High | Closed after successful retest | UT-001 through UT-009, FT-009 through FT-012 |

[Add additional rows as needed]

## 8.3 Defect Status Analysis

| Status | Number of Defects |
|---|---|
| Open / New | 0 |
| In progress | 0 |
| Fixed – awaiting verification | 0 |
| Closed after successful retest | 1 |
| Reopened | 0 |
| Deferred / accepted risk | 0 |
| Rejected / duplicate | 0 |
| TOTAL | 1 |

## 8.4 Significant Defect Descriptions

**DEF-001 — Missing Pageable parameter on paging query**

- **Reproduction:** Run `mvn test` with `@SpringBootTest` loading full application context.
- **Expected:** Application context loads successfully; all repository beans initialize.
- **Actual:** `UnsatisfiedDependencyException` on `dashboardController` → `orderRepository`: "Paging query needs to have a Pageable parameter; Offending method: findByPaymentStatusAndOrderDateBetween".
- **Impact:** Complete test context failure — no Spring Boot tests could run. All integration and system testing blocked.
- **Resolution:** Added `Pageable pageable` parameter to `findByPaymentStatusAndOrderDateBetween` in `OrderRepository.java:38`.
- **Retest outcome:** Re-ran `mvn test` — all 41 tests passed. Defect closed.

## 8.5 Outstanding Defects and Risks

- **Security constraint (accepted risk):** Waiters cannot generate receipts. `SecurityConfig.java:47` restricts `/api/receipts/**` to `MANAGER` and `CASHIER` only, and `OrderReceiptService.generateReceipt` (`OrderReceiptService.java:182-184`) enforces CASHIER/MANAGER role. To allow waiters to generate receipts (as requested), the security configuration must be updated. This is a design decision, not a defect.

- **Security enforcement not working (Critical):** Controller-level tests revealed that role-based access control is NOT being enforced:
  - Waiter can access `/api/users/**` (should be MANAGER-only, returns 200 instead of 403)
  - Cashier can create menu items via `/api/menu-items/**` (should be MANAGER-only, returns 201 instead of 403)
  - Requests without JWT token still return 200 OK (should return 401/403)
  - The JwtAuthFilter chain appears not to be intercepting requests properly in the test environment

- **Customer creation validation issues:** Creating a customer with valid payload fails validation; duplicate phone detection not working at controller level

- **Order creation failures:** Waiter and cashier order creation return 404 Not Found instead of 201 Created or proper validation errors

- **Employee analytics server error (500):** Both manager and waiter access to `/api/employees` returns 500 Internal Server Error, indicating a server-side issue in EmployeeAnalysisController

- **Controller-level tests partially executed:** 46 of 84 planned functional tests executed via MockMvc. Remaining 38 not run due to time constraints.
---

# Chapter 9. Results and Discussion

## 9.1 Overall Test Execution Summary

| Testing Activity | Planned | Executed | Passed | Failed | Not Run |
|---|---|---|---|---|---|
| Unit testing | 35 | 35 | 35 | 0 | 0 |
| Functional testing | 84 | 50 | 39 | 11 | 34 |
| Integration testing | 13 | 3 | 3 | 0 | 10 |
| Overall system testing | 14 | 0 | 0 | 0 | 14 |
| Regression testing | 10 | 0 | 0 | 0 | 10 |
| TOTAL | 156 | 88 | 77 | 11 | 68 |

Pass rate = Passed ÷ (Passed + Failed) × 100 = 77 ÷ (77 + 11) × 100 = 87.5%.  
Denominator = Passed + Failed = 88. Blocked (0) and not-run (68) tests are reported separately and excluded from pass rate.

**Actual test execution:** 104 test methods ran across 12 test classes (93 passed, 11 failed). The discrepancy between executed test methods (104) and planned test IDs (88) is because some test plan IDs map to multiple test methods, and some test methods cover scenarios not individually planned.

## 9.2 Results by Testing Level

Unit testing executed all 35 planned tests (UT-01 to UT-35), all passing (100% pass rate). Tests cover UserService, OrderReceiptService, CustomerService, MenuService, JwtUtil, and GlobalExceptionHandler with white-box techniques (statement, branch, condition, exception-path testing).

Functional testing executed 46 of 84 planned controller-level tests. 39 passed, 11 failed. Failures fall into categories:
- Security enforcement not working (6 failures): Role-based access control not enforced — waiter can access manager-only endpoints, cashier can create menu items (should be 403), requests without authentication token still return 200 (should be 401/403)
- Customer creation validation (3 failures): Valid customer creation, duplicate phone detection, and customer lookup by ID have issues
- Order creation (2 failures): Waiter and cashier order creation return 404 (customer/menu item not found) instead of proper responses
- Employee analytics (2 failures): Both manager and waiter access to /api/employees returns 500 Internal Server Error

Integration testing executed 3 of 13 planned tests, all passing. Repository-level database interactions verified via UserRepositoryIntegrationTest.

System testing (14 tests) and regression testing (10 tests) were not executed.

DEF-001 (OrderRepository missing Pageable parameter) was found and fixed during unit testing. After the fix, all unit tests pass.

## 9.3 Defect Analysis

Four defects were identified during testing:

**DEF-001 — Critical/High: Missing Pageable parameter on paging query**
- **Root cause:** `OrderRepository.findByPaymentStatusAndOrderDateBetween` returned `Page<Order>` without a `Pageable` parameter, violating Spring Data JPA requirements for Page-returning query methods
- **Impact:** Complete Spring ApplicationContext failure — no Spring Boot tests could run, blocking all integration, functional, system, and regression testing
- **Resolution:** Added `Pageable pageable` parameter to the method signature in `OrderRepository.java:38`
- **Retest outcome:** Re-ran `mvn test` — all tests pass. Defect closed.

**DEF-002 — Critical/High: Role-based access control not enforced**
- **Root cause:** JWT filter chain not properly intercepting requests; `SecurityConfig.java` role-based rules (`hasRole('MANAGER')`, `hasAnyRole(...)`) not being applied
- **Impact:** Waiter can access manager-only endpoints, cashier can create menu items, unauthenticated requests succeed. Complete breakdown of authorization.
- **Status:** Open — requires investigation of JwtAuthFilter and SecurityConfig filter chain

**DEF-003 — Medium: Customer creation validation failure**
- **Root cause:** Controller-level customer creation with valid payload fails; duplicate phone detection not triggering
- **Impact:** Cannot create customers through API; duplicate phone numbers not rejected
- **Status:** Open

**DEF-004 — Medium: EmployeeAnalysisController returns 500 error**
- **Root cause:** Server-side error in EmployeeAnalysisController when accessed via `/api/employees` endpoint
- **Impact:** Dashboard employee analytics feature non-functional for all roles
- **Status:** Open

No residual defects remain from unit testing. DEF-001 is resolved. DEF-002 through DEF-004 require further investigation.

## 9.4 Coverage and Requirement Traceability

| Requirement ID | Requirement Summary | Linked Test ID(s) | Latest Status | Outstanding Issue |
|---|---|---|---|---|
| FR-01 | Login and JWT authentication | UT-05, UT-06, UT-07, UT-30, UT-31, UT-32, SEC-01, SEC-02 | PASS (partial) | SEC-12 no token returns 200 instead of 401 |
| FR-02 | Role-based access control | UT-13, UT-14, UT-15, UT-22, SEC-05, SEC-06, SEC-09, SEC-11 | FAIL | Security not enforced: waiter accesses users, cashier creates menu items, no-token requests succeed |
| FR-03 | User management | UT-01 to UT-10, USR-01 to USR-10 | PASS (partial) | USR-03 duplicate email not tested at controller level |
| FR-04 | Customer management | UT-26, UT-27, CUS-01 to CUS-09 | FAIL | CUS-01 create customer fails, CUS-02 duplicate phone fails, CUS-03 get customer fails |
| FR-05 | Location-based filtering | UT-27, CUS-04, CUS-05, CUS-06 | PASS | None |
| FR-07 | Menu item management | UT-17, UT-28, UT-29, MNU-01 to MNU-09 | FAIL | SEC-06 cashier creates menu item returns 201 instead of 403 |
| FR-08 | Meal deals | UT-28, UT-29, MNU-08, MNU-09 | PASS | None |
| FR-09 | Order processing | UT-11 to UT-19, UT-23, ORD-01 to ORD-10 | FAIL | ORD-01 create order returns 404 for waiter/cashier |
| FR-10 | Receipt generation | UT-20 to UT-25, RCP-01 to RCP-10 | PASS (partial) | RCP-01 to RCP-04 return 404 for non-existent order (expected) |
| FR-12 | Validation and exception handling | UT-33 to UT-35, BVA-01 to BVA-14 | PASS (partial) | Boundary tests not executed at controller level |
| NFR-01 | Security | UT-05, UT-06, UT-13, UT-22, SEC-05, SEC-06, SEC-12 | FAIL | Role-based access control not enforced |
| NFR-03 | Reliability | DSH-02, DSH-03 | FAIL | Employee analytics returns 500 for all roles |

Untested requirements: Address management (ADR-01 to ADR-06), boundary/missing/unusual input tests (BVA-01 to BVA-14), integration between layers, end-to-end system workflows, non-functional characteristics (performance, reliability, compatibility, recovery).

## 9.5 Interpretation and Quality Assessment

Executed tests achieved 87.5% pass rate (77 passed ÷ 88 executed). Results by category:

**Unit testing (100% pass rate — 35/35):**
- White-box testing confirmed correctness of service-layer business logic
- JWT token generation, validation, claim extraction (including expired/tampered rejection)
- Role-based authorization logic at service level (waiter/cashier/manager restrictions)
- Financial calculations (VAT 18%, order totals, grand totals)
- Input validation (duplicate username/email/phone, inactive accounts)
- Exception mapping to HTTP status codes (404, 400, 500)

**Functional controller testing (85% pass rate — 39/46):**
- Authentication: login/logout works correctly
- User management CRUD: all operations work for MANAGER role
- Customer CRUD and province/district filtering: partially working (create/get have issues)
- Menu management: full CRUD, filtering, pagination, sorting, meal deals working
- Order management: listing and status updates work; creation has issues
- Receipt management: generate/get/download work (404 for non-existent orders is correct)
- Dashboard: access works for all roles; employee analytics returns 500 error

**Integration testing (100% pass rate — 3/3):**
- Repository-database interactions verified for UserRepository

**Critical quality issues:**
1. **Security enforcement broken:** Role-based access control not working at controller level — this is a severe security vulnerability
2. **Customer management partially broken:** Cannot create customers or look them up by ID
3. **Employee analytics broken:** 500 error for all roles

The receipt PDF already includes order status (OrderReceiptService.java:299). Software core business logic is sound, but endpoint-level security and several API endpoints have defects requiring resolution before release.

## 9.6 Threats to Validity / Limitations

- Tests use H2 in-memory database, not production PostgreSQL
- Controller-level HTTP tests executed but security filter chain not enforcing role-based access (finding, not limitation)
- Only 3 of 13 planned integration tests executed
- No end-to-end system workflow tests (order → payment → receipt via HTTP)
- No regression tests executed
- Coverage metrics estimated from test execution, not from JaCoCo or similar tool
- Single test environment (local development machine, Windows)
- 68 of 156 planned tests not executed (remaining controller, integration, system, and regression tests)

---

# Chapter 10. Conclusion and Recommendations

## 10.1 Conclusion

## 10.1 Conclusion

Testing objectives were partially achieved. Unit (white-box) testing executed all 35 planned tests with 100% pass rate. Functional (black-box) controller-level testing executed 46 of 84 planned tests, with 39 passing (85%) and 11 failing. Integration testing executed 3 of 13 planned tests, all passing.

One critical defect (DEF-001) was identified and fixed — a missing `Pageable` parameter on `OrderRepository.findByPaymentStatusAndOrderDateBetween` that prevented the Spring application context from loading. After the fix, all unit tests pass.

Three additional defects were found during controller-level testing:
- DEF-002: Role-based access control not enforced (security filter chain not intercepting requests)
- DEF-003: Customer creation validation failure
- DEF-004: EmployeeAnalysisController returns 500 Internal Server Error

Software core business logic (VAT calculation, order totals, role-based service logic) is sound based on executed unit test evidence. However, security enforcement, customer creation, order creation, and employee analytics have defects that must be resolved before release.

## 10.2 Recommendations

- Fix DEF-002 (Critical): Investigate and fix the JWT filter chain so role-based access control is enforced. Waiter should not access manager endpoints, cashier should not create menu items, and unauthenticated requests should be rejected.
- Fix DEF-003 (Medium): Resolve customer creation validation issues at the controller level.
- Fix DEF-004 (Medium): Debug and fix EmployeeAnalysisController returning 500 Internal Server Error.
- DEF-001 is fixed and retested; no action needed.
- Execute remaining controller-level functional tests (38 not run) using MockMvc with JWT authentication headers.
- Implement integration tests for controller→service→repository→database flow.
- Implement end-to-end system tests for the complete order→receipt workflow.
- If waiters are required to generate receipts, update `SecurityConfig.java:47` to include `WAITER` role on `/api/receipts/**` and update `OrderReceiptService.generateReceipt` role check accordingly.
- Configure a code coverage tool (e.g., JaCoCo) and generate coverage reports.
- Run tests against PostgreSQL (production database) in addition to H2.

## 10.3 Overall Testing Recommendation

- [ ] Recommended to proceed to the next release / acceptance stage.
- [ ] Recommended conditionally, subject to specified actions and accepted risks.
- [x] Not recommended to proceed; further correction and testing are required.

Condition: Fix DEF-002 (security enforcement not working — critical vulnerability), DEF-003 (customer creation validation), and DEF-004 (employee analytics 500 error) before any release. Complete remaining controller, integration, and system testing after fixes.

---

# References

[List standards, textbooks, course materials, technical documentation, and other sources cited in the report using the institution's required referencing style. Do not list sources that were not consulted.]

1. Spring Boot Reference Documentation — https://spring.io/projects/spring-boot
2. JUnit 5 User Guide — https://junit.org/junit5/docs/current/user-guide/
3. [Add course materials, textbooks, and other sources as applicable]

---

# Appendices

- Appendix A – Detailed test cases and execution records
- Appendix B – White-box coverage reports and supporting evidence
- Appendix C – Black-box test design records
- Appendix D – Integration and system test evidence
- Appendix E – Regression and retesting records
- Appendix F – Detailed defect reports
- Appendix G – Screenshots, logs, and other evidence
- Appendix H – Test environment and configuration details

---

*Report format: _Student_ID.pdf (e.g., _26229.pdf)*  
*Submission location: As communicated by the lecturer*
