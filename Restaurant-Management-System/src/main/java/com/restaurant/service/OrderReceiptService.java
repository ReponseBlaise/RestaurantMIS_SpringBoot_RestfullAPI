package com.restaurant.service;

import com.restaurant.dto.request.OrderRequest;
import com.restaurant.dto.response.OrderResponse;
import com.restaurant.dto.response.ReceiptResponse;
import com.restaurant.exception.BadRequestException;
import com.restaurant.exception.ResourceNotFoundException;
import com.restaurant.model.Customer;
import com.restaurant.model.MenuItem;
import com.restaurant.model.Order;
import com.restaurant.model.OrderItem;
import com.restaurant.model.Receipt;
import com.restaurant.model.User;
import com.restaurant.repository.CustomerRepository;
import com.restaurant.repository.MenuItemRepository;
import com.restaurant.repository.OrderItemRepository;
import com.restaurant.repository.OrderRepository;
import com.restaurant.repository.ReceiptRepository;
import com.restaurant.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.FileWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderReceiptService {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final MenuItemRepository menuItemRepository;
    private final OrderItemRepository orderItemRepository;
    private final ReceiptRepository receiptRepository;

    @Value("${receipt.storage.path:./receipts}")
    private String receiptStoragePath;

    @Transactional
    public OrderResponse createOrder(OrderRequest request, Long waiterId) {
        Customer customer = customerRepository.findById(request.getCustomerId())
            .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

        User waiter = userRepository.findById(waiterId)
            .orElseThrow(() -> new ResourceNotFoundException("Waiter not found"));

        if (waiter.getRole() != User.UserRole.WAITER && waiter.getRole() != User.UserRole.MANAGER) {
            throw new BadRequestException("Only waiters and managers can create orders");
        }

        String orderNumber = generateOrderNumber();

        Order order = Order.builder()
            .orderNumber(orderNumber)
            .customer(customer)
            .waiter(waiter)
            .tableNumber(request.getTableNumber())
            .orderDate(LocalDateTime.now())
            .status(Order.OrderStatus.PENDING)
            .paymentStatus(Order.PaymentStatus.PENDING)
            .totalAmount(BigDecimal.ZERO)
            .build();

        order = orderRepository.save(order);

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (OrderRequest.OrderItemRequest itemRequest : request.getItems()) {
            MenuItem menuItem = menuItemRepository.findById(itemRequest.getMenuItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found"));

            if (!menuItem.getIsAvailable()) {
                throw new BadRequestException("Menu item " + menuItem.getName() + " is not available");
            }

            BigDecimal subtotal = menuItem.getPrice().multiply(BigDecimal.valueOf(itemRequest.getQuantity()));
            totalAmount = totalAmount.add(subtotal);

            OrderItem orderItem = OrderItem.builder()
                .order(order)
                .menuItem(menuItem)
                .quantity(itemRequest.getQuantity())
                .unitPrice(menuItem.getPrice())
                .subtotal(subtotal)
                .specialInstructions(itemRequest.getSpecialInstructions())
                .build();

            orderItems.add(orderItem);
        }

        orderItemRepository.saveAll(orderItems);
        order.setTotalAmount(totalAmount);
        order = orderRepository.save(order);

        return mapToResponse(order, orderItems);
    }

    public OrderResponse getOrderById(Long id) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        List<OrderItem> orderItems = orderItemRepository.findByOrderId(id);
        return mapToResponse(order, orderItems);
    }

    public Page<OrderResponse> getAllOrders(Pageable pageable) {
        return orderRepository.findAll(pageable).map(order -> {
            List<OrderItem> orderItems = orderItemRepository.findByOrderId(order.getId());
            return mapToResponse(order, orderItems);
        });
    }

    public Page<OrderResponse> getOrdersByWaiterId(Long waiterId, Pageable pageable) {
        return orderRepository.findByWaiterId(waiterId, pageable).map(order -> {
            List<OrderItem> orderItems = orderItemRepository.findByOrderId(order.getId());
            return mapToResponse(order, orderItems);
        });
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long id, Order.OrderStatus status) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        order.setStatus(status);
        order = orderRepository.save(order);

        List<OrderItem> orderItems = orderItemRepository.findByOrderId(id);
        return mapToResponse(order, orderItems);
    }

    @Transactional
    public ReceiptResponse generateReceipt(Long orderId, Long cashierId) {
        if (receiptRepository.existsByOrderId(orderId)) {
            throw new BadRequestException("Receipt already exists for this order");
        }

        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        User cashier = userRepository.findById(cashierId)
            .orElseThrow(() -> new ResourceNotFoundException("Cashier not found"));

        if (cashier.getRole() != User.UserRole.CASHIER && cashier.getRole() != User.UserRole.MANAGER) {
            throw new BadRequestException("Only cashiers and managers can generate receipts");
        }

        if (order.getPaymentStatus() != Order.PaymentStatus.PAID) {
            throw new BadRequestException("Order must be paid before generating receipt");
        }

        String receiptNumber = generateReceiptNumber();
        BigDecimal taxAmount = order.getTotalAmount().multiply(BigDecimal.valueOf(0.18));
        BigDecimal discountAmount = BigDecimal.ZERO;

        Receipt receipt = Receipt.builder()
            .order(order)
            .receiptNumber(receiptNumber)
            .generatedBy(cashier)
            .totalAmount(order.getTotalAmount())
            .taxAmount(taxAmount)
            .discountAmount(discountAmount)
            .generatedAt(LocalDateTime.now())
            .build();

        try {
            String pdfPath = generateReceiptPDF(receipt, order);
            receipt.setPdfPath(pdfPath);
        } catch (IOException e) {
            throw new RuntimeException("Failed to generate receipt PDF", e);
        }

        receipt = receiptRepository.save(receipt);
        return mapToResponse(receipt);
    }

    public ReceiptResponse getReceiptByOrderId(Long orderId) {
        Receipt receipt = receiptRepository.findByOrderId(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Receipt not found for this order"));
        return mapToResponse(receipt);
    }

    public byte[] downloadReceipt(Long receiptId) throws IOException {
        Receipt receipt = receiptRepository.findById(receiptId)
            .orElseThrow(() -> new ResourceNotFoundException("Receipt not found"));

        Path path = Paths.get(receipt.getPdfPath());
        return Files.readAllBytes(path);
    }

    private String generateOrderNumber() {
        return "ORD-" + System.currentTimeMillis();
    }

    private String generateReceiptNumber() {
        return "RCP-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) +
            "-" + System.currentTimeMillis() % 10000;
    }

    private String generateReceiptPDF(Receipt receipt, Order order) throws IOException {
        Path directory = Paths.get(receiptStoragePath);
        if (!Files.exists(directory)) {
            Files.createDirectories(directory);
        }

        String fileName = receipt.getReceiptNumber() + ".txt";
        Path filePath = directory.resolve(fileName);

        try (FileWriter writer = new FileWriter(filePath.toFile())) {
            writer.write("========================================\n");
            writer.write("         _____  _  __    _   _           \n");
            writer.write("        |  __ \\(_)|  |  | \\ | |          \n");
            writer.write("        | |  | |_|  |__|  \\| | ___  ___ \n");
            writer.write("        | |  | | |  __| . ` |/ _ \\/ __|\n");
            writer.write("        | |__| | | |  | |\\  | (_) \\__ \\\n");
            writer.write("        |_____/|_| |_|  |_| \\_|\\___/|___/\n");
            writer.write("            YUMMY KITCHEN - KIGALI      \n");
            writer.write("     Near AUCA Gishushu Campus          \n");
            writer.write("========================================\n\n");
            writer.write("Receipt Number: " + receipt.getReceiptNumber() + "\n");
            writer.write("Order Number: " + order.getOrderNumber() + "\n");
            writer.write("Date: " + receipt.getGeneratedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + "\n");
            writer.write("Customer: " + order.getCustomer().getName() + "\n");
            writer.write("Table: " + order.getTableNumber() + "\n");
            writer.write("Waiter: " + order.getWaiter().getFullName() + "\n");
            writer.write("Cashier: " + receipt.getGeneratedBy().getFullName() + "\n\n");
            writer.write("----------------------------------------\n");
            writer.write("ITEMS:\n");
            writer.write("----------------------------------------\n");

            order.getOrderItems().forEach(item -> {
                try {
                    writer.write(String.format("%s x%d - %,.0f RWF\n",
                        item.getMenuItem().getName(),
                        item.getQuantity(),
                        item.getSubtotal()));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });

            writer.write("----------------------------------------\n");
            writer.write(String.format("Subtotal: %,.0f RWF\n", receipt.getTotalAmount()));
            writer.write(String.format("VAT (18%%): %,.0f RWF\n", receipt.getTaxAmount()));
            writer.write(String.format("Discount: %,.0f RWF\n", receipt.getDiscountAmount()));
            writer.write(String.format("TOTAL: %,.0f RWF\n",
                receipt.getTotalAmount().add(receipt.getTaxAmount()).subtract(receipt.getDiscountAmount())));
            writer.write("========================================\n");
            writer.write("     Thank you for your visit!\n");
            writer.write("========================================\n");
        }

        return filePath.toString();
    }

    private OrderResponse mapToResponse(Order order, List<OrderItem> orderItems) {
        List<OrderResponse.OrderItemResponse> itemResponses = orderItems.stream()
            .map(item -> OrderResponse.OrderItemResponse.builder()
                .id(item.getId())
                .menuItemId(item.getMenuItem().getId())
                .menuItemName(item.getMenuItem().getName())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .subtotal(item.getSubtotal())
                .specialInstructions(item.getSpecialInstructions())
                .build())
            .toList();

        return OrderResponse.builder()
            .id(order.getId())
            .orderNumber(order.getOrderNumber())
            .customerId(order.getCustomer().getId())
            .customerName(order.getCustomer().getName())
            .waiterId(order.getWaiter().getId())
            .waiterName(order.getWaiter().getFullName())
            .tableNumber(order.getTableNumber())
            .orderDate(order.getOrderDate())
            .totalAmount(order.getTotalAmount())
            .status(order.getStatus())
            .paymentMethod(order.getPaymentMethod())
            .paymentStatus(order.getPaymentStatus())
            .items(itemResponses)
            .createdAt(order.getCreatedAt())
            .build();
    }

    private ReceiptResponse mapToResponse(Receipt receipt) {
        return ReceiptResponse.builder()
            .id(receipt.getId())
            .receiptNumber(receipt.getReceiptNumber())
            .orderNumber(receipt.getOrder().getOrderNumber())
            .orderId(receipt.getOrder().getId())
            .totalAmount(receipt.getTotalAmount())
            .taxAmount(receipt.getTaxAmount())
            .discountAmount(receipt.getDiscountAmount())
            .generatedByName(receipt.getGeneratedBy().getFullName())
            .generatedAt(receipt.getGeneratedAt())
            .downloadUrl("/api/receipts/" + receipt.getId() + "/download")
            .build();
    }
}
