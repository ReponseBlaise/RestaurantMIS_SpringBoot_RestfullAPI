# Restaurant Management System

**Student ID:** 26229 | **Course:** Software Testing Techniques | **Lecturer:** Mr. Ndagijimana Adonia | **Assessment:** Final Exam Project

A full-stack restaurant management application with a Spring Boot RESTful API backend and a React frontend.

---

## Technology Stack

| Layer | Technology | Version |
|---|---|---|
| Backend Framework | Spring Boot | 4.0.3 |
| Language | Java | 17 |
| ORM | Spring Data JPA / Hibernate | — |
| Security | Spring Security + JWT (jjwt) | 0.12.3 |
| Validation | Jakarta Validation | — |
| Database (prod) | PostgreSQL | 12+ |
| Database (test) | H2 (in-memory) | — |
| PDF Generation | iText7 | 7.2.5 |
| Build | Maven (wrapper) | 3.8+ |
| Code Reduction | Lombok | 1.18.42 |
| Frontend Framework | React | 19 |
| Frontend Build | Vite | 8 |
| Styling | Tailwind CSS | 4 |

---

## Project Structure

```
RestaurantMIS_SpringBoot_RestfullAPI/
├── Restaurant-Management-System/          # Spring Boot API
│   ├── src/main/java/com/restaurant/
│   │   ├── config/
│   │   │   ├── CorsConfig.java
│   │   │   ├── DataSeeder.java            # Seeds 3 users + sample data on startup
│   │   │   ├── PasswordConfig.java
│   │   │   └── SecurityConfig.java
│   │   ├── controller/
│   │   │   ├── CustomerController.java
│   │   │   ├── DashboardController.java
│   │   │   ├── EmployeeAnalysisController.java
│   │   │   ├── LocationController.java
│   │   │   ├── MenuController.java
│   │   │   ├── OrderController.java
│   │   │   ├── ReceiptController.java
│   │   │   └── UserController.java
│   │   ├── dto/
│   │   │   ├── request/   (UserRequest, LoginRequest, CustomerRequest, OrderRequest, ...)
│   │   │   └── response/  (ApiResponse, UserResponse, OrderResponse, ReceiptResponse, ...)
│   │   ├── exception/
│   │   │   ├── BadRequestException.java
│   │   │   ├── GlobalExceptionHandler.java
│   │   │   └── ResourceNotFoundException.java
│   │   ├── model/
│   │   │   ├── Customer.java, InventoryItem.java, Location.java
│   │   │   ├── MealDeal.java, MenuItem.java, Order.java, OrderItem.java
│   │   │   ├── OrderStatusHistory.java, Receipt.java, StockMovement.java, User.java
│   │   ├── repository/    (one interface per entity)
│   │   ├── security/
│   │   │   ├── JwtAuthFilter.java
│   │   │   └── JwtUtil.java
│   │   └── service/
│   │       ├── CustomerService.java, EmployeeAnalysisService.java
│   │       ├── InventoryService.java, LocationService.java
│   │       ├── MenuService.java, OrderReceiptService.java, UserService.java
│   ├── src/main/resources/application.properties
│   ├── src/test/java/com/restaurant/
│   │   ├── controller/    (UserControllerTest, CustomerControllerTest, MenuControllerTest,
│   │   │                   OrderControllerTest, ReceiptControllerTest)
│   │   ├── exception/     (GlobalExceptionHandlerTest)
│   │   ├── repository/    (UserRepositoryIntegrationTest)
│   │   ├── security/      (JwtUtilTest)
│   │   └── service/       (UserServiceTest, CustomerServiceTest, MenuServiceTest,
│   │                       OrderReceiptServiceTest)
│   ├── mvnw / mvnw.cmd
│   └── pom.xml
│
├── restaurant-auth-frontend/              # React + Vite frontend
│   ├── src/
│   │   ├── pages/
│   │   │   ├── Dashboard.jsx
│   │   │   ├── Orders.jsx
│   │   │   ├── Menu.jsx
│   │   │   ├── Customers.jsx
│   │   │   ├── Locations.jsx
│   │   │   └── Users.jsx
│   │   ├── api.js                         # Axios-style fetch wrapper (auth headers)
│   │   ├── App.jsx                        # Auth flow, routing, nav
│   │   └── main.jsx
│   ├── package.json
│   └── vite.config.js
│
├── receipts/                              # Generated PDF receipts
├── README.md
├── SOFTWARE_TESTING_REPORT.md
└── evidence-mvn-test-output.txt
```

---

## Database Schema

### Tables (11 + 1 join table)

| Table | Key Columns |
|---|---|
| users | id, username (UNIQUE), password, full_name, role (MANAGER/WAITER/CASHIER), phone, email, is_active |
| customers | id, name, phone (UNIQUE), email, street_address, village_id (FK → locations) |
| locations | id, name, code, type (PROVINCE/DISTRICT/SECTOR/CELL/VILLAGE), parent_id (self-ref FK) |
| menu_items | id, name, description, price, category, is_available, preparation_time |
| meal_deals | id, name, description, deal_price, is_active |
| meal_deal_items | meal_deal_id (FK), menu_item_id (FK) — join table |
| orders | id, order_number (UNIQUE), customer_id (FK), waiter_id (FK), table_number, status, payment_method, payment_status, total_amount |
| order_items | id, order_id (FK), menu_item_id (FK), quantity, unit_price, subtotal, special_instructions |
| receipts | id, order_id (FK, UNIQUE), receipt_number (UNIQUE), generated_by (FK), pdf_path, total_amount, tax_amount (18% VAT), discount_amount |
| inventory_items | id, name, quantity, unit, min_threshold, reorder_point, unit_cost |
| stock_movements | id, inventory_item_id (FK), movement_type (IN/OUT), quantity, reference |

### Relationships

| Type | Entities |
|---|---|
| One-to-Many | User (waiter) → Orders |
| One-to-Many | User (cashier) → Receipts |
| One-to-Many | Customer → Orders |
| One-to-Many | Order → OrderItems |
| One-to-One | Order ↔ Receipt |
| Many-to-Many | MenuItem ↔ MealDeal (via meal_deal_items) |
| One-to-Many | InventoryItem → StockMovements |
| Self-referencing | Location → Location (parent_id, for province/district/sector/cell/village hierarchy) |

---

## Security & Role-Based Access Control

Authentication is stateless JWT. All endpoints except `/api/users/login` require a valid `Authorization: Bearer <token>` header.

| Endpoint Pattern | Method | Allowed Roles |
|---|---|---|
| `/api/users/login` | POST | Public |
| `/api/users/**` | ALL | MANAGER |
| `/api/menu-items/**` | GET | MANAGER, WAITER, CASHIER |
| `/api/menu-items/**` | POST/PUT/DELETE | MANAGER |
| `/api/customers/**` | GET | MANAGER, WAITER, CASHIER |
| `/api/customers/**` | POST/PUT/DELETE | MANAGER |
| `/api/locations/**` | ALL | MANAGER |
| `/api/dashboard/**` | ALL | MANAGER, WAITER, CASHIER |
| `/api/employees/**` | ALL | MANAGER |
| `/api/orders/**` | ALL | MANAGER, WAITER, CASHIER |
| `/api/receipts/**` | ALL | MANAGER, CASHIER |

Additional service-level checks (via `X-User-Id` header):
- Create order: user must be WAITER or MANAGER
- Generate receipt: user must be CASHIER or MANAGER
- Order must have `paymentStatus = PAID` before a receipt can be generated

### Seeded Users (DataSeeder)

| Role | Username | Password |
|---|---|---|
| MANAGER | manager | password |
| WAITER | waiter | password |
| CASHIER | cashier | password |

---

## API Endpoints

All responses use the envelope: `{ success, message, data, timestamp }`.

### Authentication
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/users/login` | Login — returns `UserResponse` with JWT token |

### Users (MANAGER only)
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/users` | Create user |
| GET | `/api/users/{id}` | Get user |
| GET | `/api/users?page&size&sortBy&sortDir` | List users (paginated) |
| PUT | `/api/users/{id}` | Update user |
| DELETE | `/api/users/{id}` | Delete user |

### Customers
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/customers` | Create customer |
| GET | `/api/customers/{id}` | Get customer |
| GET | `/api/customers?page&size&sortBy&sortDir` | List (paginated) |
| GET | `/api/customers/province/{province}` | Filter by province |
| GET | `/api/customers/district/{district}` | Filter by district |
| GET | `/api/customers/sector/{sector}` | Filter by sector |
| GET | `/api/customers/cell/{cell}` | Filter by cell |
| GET | `/api/customers/village/{village}` | Filter by village |
| PUT | `/api/customers/{id}` | Update customer |
| DELETE | `/api/customers/{id}` | Delete customer (cascades to addresses) |

### Menu
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/menu-items` | Create item (MANAGER) |
| GET | `/api/menu-items/{id}` | Get item |
| GET | `/api/menu-items?page&size&sortBy&sortDir` | List (paginated) |
| GET | `/api/menu-items/category/{category}` | Filter by category |
| PUT | `/api/menu-items/{id}` | Update item (MANAGER) |
| DELETE | `/api/menu-items/{id}` | Delete item (MANAGER) |
| POST | `/api/menu-items/meal-deals` | Create meal deal (MANAGER) |
| GET | `/api/menu-items/meal-deals/{id}` | Get meal deal |
| GET | `/api/menu-items/meal-deals?page&size` | List meal deals |

### Orders
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/orders` | Create order (`X-User-Id` = waiter/manager id) |
| GET | `/api/orders/{id}` | Get order |
| GET | `/api/orders?page&size&sortBy&sortDir` | List (paginated) |
| GET | `/api/orders/waiter/{waiterId}` | Orders by waiter |
| PUT | `/api/orders/{id}/status?status=` | Update order status |
| PATCH | `/api/orders/{id}/payment-status?paymentStatus=` | Update payment status |

Order status flow: `PENDING → CONFIRMED → PREPARING → READY → DELIVERED/SERVED → PAID` or `CANCELLED`

### Receipts
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/receipts/order/{orderId}` | Generate receipt PDF (`X-User-Id` = cashier/manager id) |
| GET | `/api/receipts/order/{orderId}` | Get receipt by order |
| GET | `/api/receipts/{receiptId}/download` | Download PDF bytes |

### Dashboard
| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/dashboard?userId=` | Role-filtered stats (MANAGER: all counts; WAITER: own orders; CASHIER: own receipts/revenue) |

---

## Business Rules

- Username and email must be unique
- Customer phone must be unique
- Inactive users cannot log in
- Only WAITER or MANAGER can create orders
- Only CASHIER or MANAGER can generate receipts
- Unavailable menu items cannot be ordered
- Receipt requires `paymentStatus = PAID`; one receipt per order
- VAT = 18% of order total; grand total = total + tax − discount
- Order number format: `ORD-<timestamp>`
- Receipt number format: `RCP-<yyyyMMdd>-<timestamp%10000>`

---

## Error Handling

| Exception | HTTP Status |
|---|---|
| `ResourceNotFoundException` | 404 |
| `BadRequestException` | 400 |
| `AccessDeniedException` | 403 |
| Unauthenticated request | 401 |
| `MethodArgumentNotValidException` | 400 |
| Generic `Exception` | 500 |

---

## Running the Project

### Prerequisites
- Java 17+
- PostgreSQL 12+ (for production)
- Node.js 18+ (for frontend)

### Backend

1. Configure `src/main/resources/application.properties`:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/restaurant_db
spring.datasource.username=<your_db_user>
spring.datasource.password=<your_db_password>
spring.jpa.hibernate.ddl-auto=update
```

2. Run:
```bash
cd Restaurant-Management-System
.\mvnw.cmd spring-boot:run
```

API available at `http://localhost:8080`.

### Frontend

```bash
cd restaurant-auth-frontend
npm install
npm run dev
```

Frontend available at `http://localhost:5173`. Vite proxies `/api/**` to `http://localhost:8080`.

---

## Running Tests

Tests use H2 in-memory database — no PostgreSQL required.

```bash
cd Restaurant-Management-System
.\mvnw.cmd test
```

**Test suite: 104 tests, 0 failures** across 12 test classes:

| Class | Tests | Scope |
|---|---|---|
| `UserControllerTest` | controller | MockMvc + Spring Security |
| `CustomerControllerTest` | controller | MockMvc + Spring Security |
| `MenuControllerTest` | controller | MockMvc + Spring Security |
| `OrderControllerTest` | controller | MockMvc + Spring Security |
| `ReceiptControllerTest` | controller | MockMvc + Spring Security |
| `GlobalExceptionHandlerTest` | exception | All exception → status mappings |
| `UserRepositoryIntegrationTest` | repository | @DataJpaTest / H2 |
| `JwtUtilTest` | security | Token generation & validation |
| `UserServiceTest` | service | JUnit 5 + Mockito |
| `CustomerServiceTest` | service | JUnit 5 + Mockito |
| `MenuServiceTest` | service | JUnit 5 + Mockito |
| `OrderReceiptServiceTest` | service | JUnit 5 + Mockito |

---

## Frontend Pages

| Page | Roles | Description |
|---|---|---|
| Dashboard | All | Role-filtered stats and quick-nav cards |
| Orders | All | Create, view, update status/payment |
| Menu | All (write: MANAGER) | Menu items and meal deals |
| Customers | All (write: MANAGER) | Customer list with location filtering |
| Locations | MANAGER | Rwandan location hierarchy management |
| Users | MANAGER | User CRUD |

The frontend stores the authenticated user (including JWT token) in `sessionStorage`. Every API request automatically attaches `Authorization: Bearer <token>` and `X-User-Id` headers via `api.js`.
