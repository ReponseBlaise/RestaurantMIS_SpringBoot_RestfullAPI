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

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.itextpdf.kernel.colors.Color;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.font.StandardFonts;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.property.HorizontalAlignment;
import com.itextpdf.layout.property.TextAlignment;
import com.itextpdf.layout.property.UnitValue;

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
    public OrderResponse updatePaymentStatus(Long id, Order.PaymentStatus paymentStatus) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        order.setPaymentStatus(paymentStatus);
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

        String fileName = receipt.getReceiptNumber() + ".pdf";
        Path filePath = directory.resolve(fileName);

        Color emerald = new DeviceRgb(16, 185, 129);
        Color emeraldDark = new DeviceRgb(6, 78, 59);
        Color gray = new DeviceRgb(100, 116, 139);
        Color white = com.itextpdf.kernel.colors.Color.WHITE;

        PdfFont boldFont = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
        PdfFont regularFont = PdfFontFactory.createFont(StandardFonts.HELVETICA);

        try (PdfWriter writer = new PdfWriter(filePath.toFile());
             PdfDocument pdfDoc = new PdfDocument(writer);
             Document document = new Document(pdfDoc)) {

            pdfDoc.setDefaultPageSize(PageSize.A4.rotate());

            // Header band
            Table headerTable = new Table(UnitValue.createPercentValue(100));
            headerTable.setWidth(UnitValue.createPercentValue(100));
            Cell logoCell = new Cell();
            Paragraph logoText = new Paragraph("YUMMY KITCHEN")
                .setFont(boldFont).setFontSize(26).setFontColor(emeraldDark)
                .setTextAlignment(TextAlignment.CENTER);
            logoCell.add(logoText);
            logoCell.setBorder(null);
            logoCell.setTextAlignment(TextAlignment.CENTER);
            headerTable.addCell(logoCell);

            Paragraph headerSub = new Paragraph("Near AUCA Gishushu Campus — Kigali, Rwanda")
                .setFont(regularFont).setFontSize(10).setFontColor(gray)
                .setTextAlignment(TextAlignment.CENTER);
            Cell subCell = new Cell().add(headerSub).setBorder(null);
            subCell.setTextAlignment(TextAlignment.CENTER);
            Table subTable = new Table(UnitValue.createPercentValue(100));
            subTable.setWidth(UnitValue.createPercentValue(100));
            subTable.addCell(subCell);

            document.add(headerTable);
            document.add(subTable);

            Paragraph title = new Paragraph("SALES RECEIPT")
                .setFont(boldFont).setFontSize(22).setFontColor(emeraldDark)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginBottom(20);
            document.add(title);

            // Receipt info table
            Table infoTable = new Table(UnitValue.createPercentValue(new float[]{30, 20, 30, 20}));
            infoTable.setWidth(UnitValue.createPercentValue(100));

            addInfoCell(infoTable, "Receipt #:", receipt.getReceiptNumber(), boldFont, regularFont);
            addInfoCell(infoTable, "Order #:", order.getOrderNumber(), boldFont, regularFont);
            addInfoCell(infoTable, "Date:", receipt.getGeneratedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")), boldFont, regularFont);
            addInfoCell(infoTable, "Table:", String.valueOf(order.getTableNumber()), boldFont, regularFont);
            addInfoCell(infoTable, "Customer:", order.getCustomer().getName(), boldFont, regularFont);
            addInfoCell(infoTable, "Cashier:", receipt.getGeneratedBy().getFullName(), boldFont, regularFont);
            addInfoCell(infoTable, "Waiter:", order.getWaiter() != null ? order.getWaiter().getFullName() : "—", boldFont, regularFont);
            addInfoCell(infoTable, "Status:", order.getStatus().toString(), boldFont, regularFont);

            document.add(infoTable);

            // Items table
            Paragraph itemsTitle = new Paragraph("ITEMS")
                .setFont(boldFont).setFontSize(14).setFontColor(emeraldDark)
                .setMarginTop(20).setMarginBottom(8);
            document.add(itemsTitle);

            Table itemsTable = new Table(UnitValue.createPercentValue(new float[]{45, 15, 20, 20}));
            itemsTable.setWidth(UnitValue.createPercentValue(100));

            Cell headerItem = new Cell().add(new Paragraph("Item").setFont(boldFont).setFontSize(10).setFontColor(white));
            headerItem.setBackgroundColor(emeraldDark);
            headerItem.setTextAlignment(TextAlignment.LEFT);
            itemsTable.addHeaderCell(headerItem);

            Cell headerQty = new Cell().add(new Paragraph("Qty").setFont(boldFont).setFontSize(10).setFontColor(white));
            headerQty.setBackgroundColor(emeraldDark);
            headerQty.setTextAlignment(TextAlignment.CENTER);
            itemsTable.addHeaderCell(headerQty);

            Cell headerPrice = new Cell().add(new Paragraph("Unit Price").setFont(boldFont).setFontSize(10).setFontColor(white));
            headerPrice.setBackgroundColor(emeraldDark);
            headerPrice.setTextAlignment(TextAlignment.RIGHT);
            itemsTable.addHeaderCell(headerPrice);

            Cell headerSubtotal = new Cell().add(new Paragraph("Subtotal").setFont(boldFont).setFontSize(10).setFontColor(white));
            headerSubtotal.setBackgroundColor(emeraldDark);
            headerSubtotal.setTextAlignment(TextAlignment.RIGHT);
            itemsTable.addHeaderCell(headerSubtotal);

            for (OrderItem item : order.getOrderItems()) {
                itemsTable.addCell(new Cell().add(new Paragraph(item.getMenuItem().getName()).setFont(regularFont).setFontSize(9)));
                itemsTable.addCell(new Cell().add(new Paragraph(String.valueOf(item.getQuantity())).setFont(regularFont).setFontSize(9).setTextAlignment(TextAlignment.CENTER)));
                itemsTable.addCell(new Cell().add(new Paragraph(String.format("%,.0f RWF", item.getUnitPrice())).setFont(regularFont).setFontSize(9).setTextAlignment(TextAlignment.RIGHT)));
                itemsTable.addCell(new Cell().add(new Paragraph(String.format("%,.0f RWF", item.getSubtotal())).setFont(regularFont).setFontSize(9).setTextAlignment(TextAlignment.RIGHT)));
            }

            document.add(itemsTable);

            // Totals table
            Table totalsTable = new Table(UnitValue.createPercentValue(new float[]{70, 30}));
            totalsTable.setWidth(UnitValue.createPercentValue(100));
            totalsTable.setHorizontalAlignment(HorizontalAlignment.RIGHT);

            addTotalsCell(totalsTable, "Subtotal:", String.format("%,.0f RWF", receipt.getTotalAmount()), boldFont, regularFont, false);
            addTotalsCell(totalsTable, "VAT (18%):", "+ " + String.format("%,.0f RWF", receipt.getTaxAmount()), boldFont, regularFont, false);
            addTotalsCell(totalsTable, "Discount:", String.format("-%,.0f RWF", receipt.getDiscountAmount()), boldFont, regularFont, false);

            Cell totalLabel = new Cell().add(new Paragraph("TOTAL").setFont(boldFont).setFontSize(12).setFontColor(emeraldDark));
            totalLabel.setBorderTop(com.itextpdf.layout.border.SolidBorder.value(2));
            totalLabel.setBorderLeft(null);
            totalLabel.setBorderRight(null);
            totalLabel.setBorderBottom(null);
            totalLabel.setPaddingTop(8);
            totalsTable.addCell(totalLabel);

            BigDecimal grandTotal = receipt.getTotalAmount().add(receipt.getTaxAmount()).subtract(receipt.getDiscountAmount());
            Cell totalValue = new Cell().add(new Paragraph(String.format("%,.0f RWF", grandTotal)).setFont(boldFont).setFontSize(14).setFontColor(emeraldDark));
            totalValue.setBorderTop(com.itextpdf.layout.border.SolidBorder.value(2));
            totalValue.setBorderLeft(null);
            totalValue.setBorderRight(null);
            totalValue.setBorderBottom(null);
            totalValue.setPaddingTop(8);
            totalValue.setTextAlignment(TextAlignment.RIGHT);
            totalsTable.addCell(totalValue);

            document.add(totalsTable);

            // Footer
            document.add(new Paragraph(" ").setMarginTop(30));
            Paragraph footer = new Paragraph("Thank you for your visit!\nYummy Kitchen — Kigali, Rwanda")
                .setFont(regularFont).setFontSize(10).setFontColor(gray)
                .setTextAlignment(TextAlignment.CENTER);
            document.add(footer);

            return filePath.toString();
        }
    }

    private void addInfoCell(Table table, String label, String value, PdfFont boldFont, PdfFont regularFont) {
        Cell labelCell = new Cell().add(new Paragraph(label).setFont(boldFont).setFontSize(9).setFontColor(new DeviceRgb(100, 116, 139)));
        labelCell.setBorderBottom(com.itextpdf.layout.border.SolidBorder.value(0.5f)).setBorderBottomColor(new DeviceRgb(229, 231, 235));
        labelCell.setPadding(4);
        table.addCell(labelCell);

        Cell valueCell = new Cell().add(new Paragraph(value).setFont(regularFont).setFontSize(9));
        valueCell.setBorderBottom(com.itextpdf.layout.border.SolidBorder.value(0.5f)).setBorderBottomColor(new DeviceRgb(229, 231, 235));
        valueCell.setPadding(4);
        table.addCell(valueCell);
    }

    private void addTotalsCell(Table table, String label, String value, PdfFont boldFont, PdfFont regularFont, boolean isTotal) {
        Cell labelCell = new Cell().add(new Paragraph(label).setFont(boldFont).setFontSize(10));
        labelCell.setBorder(null).setPadding(3);
        labelCell.setTextAlignment(TextAlignment.RIGHT);
        table.addCell(labelCell);

        Cell valueCell = new Cell().add(new Paragraph(value).setFont(regularFont).setFontSize(10));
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
