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

import java.math.BigDecimal;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.Color;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.borders.SolidBorder;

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
            .orElseThrow(() -> new ResourceNotFoundException("Customer not found. Please check the customer ID."));

        User waiter = userRepository.findById(waiterId)
            .orElseThrow(() -> new ResourceNotFoundException("Staff member not found. Please check the user ID."));

        if (waiter.getRole() != User.UserRole.WAITER && waiter.getRole() != User.UserRole.MANAGER) {
            throw new BadRequestException("Only waiters and managers are allowed to create orders.");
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
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found. It may have been removed from the menu."));

            if (!menuItem.getIsAvailable()) {
                throw new BadRequestException("'" + menuItem.getName() + "' is currently unavailable. Please remove it from the order.");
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

        // Auto-generate receipt on order creation
        try {
            generateReceipt(order.getId(), waiter.getId());
        } catch (Exception ignored) {
            // Receipt generation failure should not block order creation
        }

        return mapToResponse(order, orderItems);
    }

    public OrderResponse getOrderById(Long id) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found. It may have been deleted."));
        List<OrderItem> orderItems = orderItemRepository.findByOrderId(id);
        return mapToResponse(order, orderItems);
    }

    public Page<OrderResponse> getAllOrders(Pageable pageable) {
        return orderRepository.findAllWithItems(pageable).map(order -> {
            List<OrderItem> orderItems = new ArrayList<>(order.getOrderItems());
            return mapToResponse(order, orderItems);
        });
    }

    public Page<OrderResponse> getOrdersByWaiterId(Long waiterId, Pageable pageable) {
        return orderRepository.findByWaiterIdWithItems(waiterId, pageable).map(order -> {
            List<OrderItem> orderItems = new ArrayList<>(order.getOrderItems());
            return mapToResponse(order, orderItems);
        });
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long id, Order.OrderStatus status, Long userId) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found. It may have been deleted."));

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Staff member not found. Please check the user ID."));

        checkOrderAccess(order, user);

        order.setStatus(status);
        order = orderRepository.save(order);

        List<OrderItem> orderItems = orderItemRepository.findByOrderId(id);
        return mapToResponse(order, orderItems);
    }

    @Transactional
    public OrderResponse cancelOrder(Long id, Long userId) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found. It may have been deleted."));

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Staff member not found. Please check the user ID."));

        checkOrderAccess(order, user);

        if (order.getStatus() == Order.OrderStatus.CANCELLED) {
            throw new BadRequestException("Order is already cancelled.");
        }

        if (order.getStatus() == Order.OrderStatus.DELIVERED || order.getStatus() == Order.OrderStatus.SERVED) {
            throw new BadRequestException("Cannot cancel a delivered or served order.");
        }

        order.setStatus(Order.OrderStatus.CANCELLED);
        order = orderRepository.save(order);

        List<OrderItem> orderItems = orderItemRepository.findByOrderId(id);
        return mapToResponse(order, orderItems);
    }

    @Transactional
    public OrderResponse modifyOrder(Long id, OrderRequest request, Long userId) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found. It may have been deleted."));

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Staff member not found. Please check the user ID."));

        checkOrderAccess(order, user);

        if (order.getStatus() == Order.OrderStatus.CANCELLED || order.getStatus() == Order.OrderStatus.DELIVERED) {
            throw new BadRequestException("Cannot modify a cancelled or delivered order.");
        }

        Customer customer = customerRepository.findById(request.getCustomerId())
            .orElseThrow(() -> new ResourceNotFoundException("Customer not found. Please check the customer ID."));
        order.setCustomer(customer);
        order.setTableNumber(request.getTableNumber());

        orderItemRepository.deleteByOrderId(id);

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        for (OrderRequest.OrderItemRequest itemRequest : request.getItems()) {
            MenuItem menuItem = menuItemRepository.findById(itemRequest.getMenuItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found. It may have been removed from the menu."));

            if (!menuItem.getIsAvailable()) {
                throw new BadRequestException("'" + menuItem.getName() + "' is currently unavailable. Please remove it from the order.");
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

        // Auto-update existing receipt PDF when order is modified
        try {
            Receipt existingReceipt = receiptRepository.findByOrderId(id).orElse(null);
            if (existingReceipt != null) {
                existingReceipt.setTotalAmount(order.getTotalAmount());
                existingReceipt.setTaxAmount(order.getTotalAmount().multiply(BigDecimal.valueOf(0.18)));
                existingReceipt.setGeneratedAt(LocalDateTime.now());

                String oldPdfPath = existingReceipt.getPdfPath();
                if (oldPdfPath != null && !oldPdfPath.isBlank()) {
                    Path oldPath = Paths.get(oldPdfPath);
                    if (Files.exists(oldPath)) {
                        Files.delete(oldPath);
                    }
                }

                String newPdfPath = generateReceiptPDF(existingReceipt, order);
                existingReceipt.setPdfPath(newPdfPath);
                receiptRepository.save(existingReceipt);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to auto-update receipt PDF", e);
        }

        List<OrderItem> savedItems = orderItemRepository.findByOrderId(id);
        return mapToResponse(order, savedItems);
    }

    private void checkOrderAccess(Order order, User user) {
        if (user.getRole() == User.UserRole.MANAGER || user.getRole() == User.UserRole.CASHIER) {
            return;
        }
        if (order.getWaiter() == null || !order.getWaiter().getId().equals(user.getId())) {
            throw new BadRequestException("You can only access your own orders.");
        }
    }

    @Transactional
    public OrderResponse updatePaymentStatus(Long id, Order.PaymentStatus paymentStatus, Long userId) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found. It may have been deleted."));

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Staff member not found. Please check the user ID."));

        if (user.getRole() != User.UserRole.CASHIER) {
            throw new BadRequestException("Only cashiers are allowed to update payment status to paid.");
        }

        order.setPaymentStatus(paymentStatus);
        order = orderRepository.save(order);

        List<OrderItem> orderItems = orderItemRepository.findByOrderId(id);
        return mapToResponse(order, orderItems);
    }

    @Transactional
    public ReceiptResponse generateReceipt(Long orderId, Long cashierId) {
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found. It may have been deleted."));

        User cashier = userRepository.findById(cashierId)
            .orElseThrow(() -> new ResourceNotFoundException("Staff member not found. Please check the user ID."));

        if (cashier.getRole() != User.UserRole.CASHIER && cashier.getRole() != User.UserRole.MANAGER && cashier.getRole() != User.UserRole.WAITER) {
            throw new BadRequestException("Only cashiers, managers, and waiters are allowed to generate receipts.");
        }

        Receipt existing = receiptRepository.findByOrderId(orderId).orElse(null);

        String receiptNumber = generateReceiptNumber();
        BigDecimal taxRate = BigDecimal.valueOf(0.18);
        BigDecimal taxAmount = order.getTotalAmount().multiply(taxRate);
        BigDecimal discountAmount = BigDecimal.ZERO;

        Receipt receipt;
        if (existing != null) {
            receipt = existing;
            receipt.setReceiptNumber(receiptNumber);
            receipt.setGeneratedBy(cashier);
            receipt.setTotalAmount(order.getTotalAmount());
            receipt.setTaxAmount(taxAmount);
            receipt.setDiscountAmount(discountAmount);
            receipt.setGeneratedAt(LocalDateTime.now());
        } else {
            receipt = Receipt.builder()
                .order(order)
                .receiptNumber(receiptNumber)
                .generatedBy(cashier)
                .totalAmount(order.getTotalAmount())
                .taxAmount(taxAmount)
                .discountAmount(discountAmount)
                .generatedAt(LocalDateTime.now())
                .build();
        }

        try {
            String pdfPath = generateReceiptPDF(receipt, order);
            receipt.setPdfPath(pdfPath);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate receipt PDF", e);
        }

        receipt = receiptRepository.save(receipt);
        return mapToResponse(receipt);
    }

    public ReceiptResponse getReceiptByOrderId(Long orderId) {
        Receipt receipt = receiptRepository.findByOrderId(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("No receipt found for this order."));
        return mapToResponse(receipt);
    }

    public byte[] downloadReceipt(Long receiptId) throws IOException {
        Receipt receipt = receiptRepository.findById(receiptId)
            .orElseThrow(() -> new ResourceNotFoundException("Receipt not found. It may have been deleted."));

        String pdfPath = receipt.getPdfPath();
        Path path = pdfPath != null ? Paths.get(pdfPath) : null;

        if (path == null || !Files.exists(path)) {
            Order order = orderRepository.findById(receipt.getOrder().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found. It may have been deleted."));
            pdfPath = generateReceiptPDF(receipt, order);
            receipt.setPdfPath(pdfPath);
            receiptRepository.save(receipt);
            path = Paths.get(pdfPath);
        }

        if (!Files.exists(path)) {
            throw new ResourceNotFoundException("Receipt PDF file not found on server.");
        }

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

        String fileName = receipt.getReceiptNumber() + ".pdf";
        Path filePath = directory.resolve(fileName);

        Color emerald = new DeviceRgb(16, 185, 129);
        Color emeraldDark = new DeviceRgb(6, 78, 59);
        Color gray = new DeviceRgb(100, 116, 139);
        Color white = new DeviceRgb(255, 255, 255);

        try (PdfWriter writer = new PdfWriter(filePath.toFile());
             PdfDocument pdfDoc = new PdfDocument(writer);
             Document document = new Document(pdfDoc)) {

            pdfDoc.setDefaultPageSize(PageSize.A4);
            document.setMargins(40, 50, 40, 50);

            // ── Header: logo + restaurant name ──────────────────────────────
            Table logoTable = new Table(1);
            logoTable.setWidth(UnitValue.createPercentValue(100));
            Cell logoCell = new Cell().setBorder(null).setTextAlignment(TextAlignment.CENTER);

            try {
                java.io.InputStream logoStream = getClass().getClassLoader().getResourceAsStream("logo.svg");
                if (logoStream != null) {
                    Image logoImage = new Image(ImageDataFactory.create(logoStream.readAllBytes()));
                    logoImage.scaleToFit(80f, 80f);
                    logoImage.setHorizontalAlignment(HorizontalAlignment.CENTER);
                    logoCell.add(logoImage);
                }
            } catch (Exception ignored) {}

            logoCell.add(new Paragraph("YUMMY KITCHEN")
                .setFontSize(26).setFontColor(emeraldDark).setBold().setTextAlignment(TextAlignment.CENTER));
            logoCell.add(new Paragraph("Near AUCA Gishushu Campus — Kigali, Rwanda")
                .setFontSize(10).setFontColor(gray).setTextAlignment(TextAlignment.CENTER));
            logoTable.addCell(logoCell);
            document.add(logoTable);

            // Divider
            Table divider = new Table(1).setWidth(UnitValue.createPercentValue(100));
            Cell divCell = new Cell().add(new Paragraph(" ").setMarginTop(4).setMarginBottom(4));
            divCell.setBorderBottom(new SolidBorder(emeraldDark, 1.5f))
                   .setBorderTop(null).setBorderLeft(null).setBorderRight(null);
            divider.addCell(divCell);
            document.add(divider);

            document.add(new Paragraph("SALES RECEIPT")
                .setFontSize(16).setFontColor(emeraldDark).setBold()
                .setTextAlignment(TextAlignment.CENTER).setMarginTop(10).setMarginBottom(12));

            // ── Receipt info: 2-column label/value pairs ─────────────────────
            Table infoTable = new Table(new float[]{25, 25, 25, 25});
            infoTable.setWidth(UnitValue.createPercentValue(100));

            addInfoCell(infoTable, "Receipt #:", receipt.getReceiptNumber());
            addInfoCell(infoTable, "Order #:", order.getOrderNumber());
            addInfoCell(infoTable, "Date:", receipt.getGeneratedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
            addInfoCell(infoTable, "Table:", String.valueOf(order.getTableNumber()));
            addInfoCell(infoTable, "Customer:", order.getCustomer() != null ? order.getCustomer().getName() : "Unknown");
            addInfoCell(infoTable, "Cashier:", receipt.getGeneratedBy().getFullName());
            addInfoCell(infoTable, "Waiter:", order.getWaiter() != null ? order.getWaiter().getFullName() : "—");
            addInfoCell(infoTable, "Payment Status:", order.getPaymentStatus().toString());
            document.add(infoTable);

            // ── Items table ──────────────────────────────────────────────────
            document.add(new Paragraph("ORDER ITEMS")
                .setFontSize(12).setFontColor(emeraldDark).setBold()
                .setMarginTop(16).setMarginBottom(6));

            Table itemsTable = new Table(new float[]{50, 10, 20, 20});
            itemsTable.setWidth(UnitValue.createPercentValue(100));

            for (String[] h : new String[][]{{"Item", "LEFT"}, {"Qty", "CENTER"}, {"Unit Price", "RIGHT"}, {"Subtotal", "RIGHT"}}) {
                Cell hc = new Cell().add(new Paragraph(h[0]).setFontSize(10).setFontColor(white).setBold());
                hc.setBackgroundColor(emeraldDark).setPadding(6);
                hc.setTextAlignment(h[1].equals("CENTER") ? TextAlignment.CENTER : h[1].equals("RIGHT") ? TextAlignment.RIGHT : TextAlignment.LEFT);
                itemsTable.addHeaderCell(hc);
            }

            boolean alt = false;
            Color rowAlt = new DeviceRgb(236, 253, 245);
            for (OrderItem item : order.getOrderItems()) {
                Color bg = alt ? rowAlt : white;
                Cell c1 = new Cell().add(new Paragraph(item.getMenuItem().getName()).setFontSize(10));
                c1.setBackgroundColor(bg).setPadding(5);
                Cell c2 = new Cell().add(new Paragraph(String.valueOf(item.getQuantity())).setFontSize(10).setTextAlignment(TextAlignment.CENTER));
                c2.setBackgroundColor(bg).setPadding(5);
                Cell c3 = new Cell().add(new Paragraph(String.format("%,.0f RWF", item.getUnitPrice())).setFontSize(10).setTextAlignment(TextAlignment.RIGHT));
                c3.setBackgroundColor(bg).setPadding(5);
                Cell c4 = new Cell().add(new Paragraph(String.format("%,.0f RWF", item.getSubtotal())).setFontSize(10).setTextAlignment(TextAlignment.RIGHT));
                c4.setBackgroundColor(bg).setPadding(5);
                itemsTable.addCell(c1).addCell(c2).addCell(c3).addCell(c4);
                if (item.getSpecialInstructions() != null && !item.getSpecialInstructions().isBlank()) {
                    Cell note = new Cell(1, 4).add(new Paragraph("Note: " + item.getSpecialInstructions()).setFontSize(9).setFontColor(gray).setItalic());
                    note.setBackgroundColor(bg).setPadding(4).setBorderTop(null);
                    itemsTable.addCell(note);
                }
                alt = !alt;
            }
            document.add(itemsTable);

            // ── Totals ───────────────────────────────────────────────────────
            BigDecimal subtotal = receipt.getTotalAmount();
            BigDecimal taxRate = BigDecimal.valueOf(0.18);
            BigDecimal vatAmount = subtotal.multiply(taxRate);
            BigDecimal discountAmount = receipt.getDiscountAmount();
            BigDecimal grandTotal = subtotal.add(vatAmount).subtract(discountAmount);

            Table totalsTable = new Table(new float[]{70, 30});
            totalsTable.setWidth(UnitValue.createPercentValue(50));
            totalsTable.setHorizontalAlignment(HorizontalAlignment.RIGHT).setMarginTop(10);

            addTotalsCell(totalsTable, "Subtotal:", String.format("%,.0f RWF", subtotal), false);
            addTotalsCell(totalsTable, "VAT (18%):", String.format("+%,.0f RWF", vatAmount), false);
            addTotalsCell(totalsTable, "Discount:", String.format("-%,.0f RWF", discountAmount), false);

            Cell totalLabel = new Cell().add(new Paragraph("GRAND TOTAL").setFontSize(12).setFontColor(emeraldDark).setBold());
            totalLabel.setBorderTop(new SolidBorder(emeraldDark, 1.5f)).setBorderLeft(null).setBorderRight(null).setBorderBottom(null).setPaddingTop(8);
            totalsTable.addCell(totalLabel);
            Cell totalValue = new Cell().add(new Paragraph(String.format("%,.0f RWF", grandTotal)).setFontSize(12).setFontColor(emeraldDark).setBold().setTextAlignment(TextAlignment.RIGHT));
            totalValue.setBorderTop(new SolidBorder(emeraldDark, 1.5f)).setBorderLeft(null).setBorderRight(null).setBorderBottom(null).setPaddingTop(8).setTextAlignment(TextAlignment.RIGHT);
            totalsTable.addCell(totalValue);
            document.add(totalsTable);

            // ── Footer ───────────────────────────────────────────────────────
            document.add(new Paragraph(" ").setMarginTop(30));
            document.add(divider);
            document.add(new Paragraph("Thank you for dining with us!  |  Yummy Kitchen — Kigali, Rwanda")
                .setFontSize(10).setFontColor(gray).setTextAlignment(TextAlignment.CENTER).setMarginTop(8));

            return filePath.toString();
        }
    }

    private void addInfoCell(Table table, String label, String value) {
        Cell labelCell = new Cell().add(new Paragraph(label).setFontSize(10).setFontColor(new DeviceRgb(100, 116, 139)).setBold());
        labelCell.setBorderBottom(new SolidBorder(new DeviceRgb(229, 231, 235), 0.5f)).setPadding(5);
        table.addCell(labelCell);

        Cell valueCell = new Cell().add(new Paragraph(value).setFontSize(10));
        valueCell.setBorderBottom(new SolidBorder(new DeviceRgb(229, 231, 235), 0.5f)).setPadding(5);
        table.addCell(valueCell);
    }

    private void addTotalsCell(Table table, String label, String value, boolean isTotal) {
        Cell labelCell = new Cell().add(new Paragraph(label).setFontSize(10));
        labelCell.setBorder(null).setPadding(3);
        labelCell.setTextAlignment(TextAlignment.RIGHT);
        table.addCell(labelCell);

        Cell valueCell = new Cell().add(new Paragraph(value).setFontSize(10));
        valueCell.setBorder(null).setPadding(3);
        valueCell.setTextAlignment(TextAlignment.RIGHT);
        table.addCell(valueCell);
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
            .receiptId(order.getReceipt() != null ? order.getReceipt().getId() : null)
            .receiptNumber(order.getReceipt() != null ? order.getReceipt().getReceiptNumber() : null)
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
