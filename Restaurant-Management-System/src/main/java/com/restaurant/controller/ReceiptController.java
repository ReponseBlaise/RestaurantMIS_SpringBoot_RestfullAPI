package com.restaurant.controller;

import com.restaurant.dto.response.ApiResponse;
import com.restaurant.dto.response.ReceiptResponse;
import com.restaurant.service.OrderReceiptService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;

@RestController
@RequestMapping("/api/receipts")
@RequiredArgsConstructor
public class ReceiptController {
    private final OrderReceiptService orderReceiptService;

    @PostMapping("/order/{orderId}")
    public ResponseEntity<ApiResponse<ReceiptResponse>> generateReceipt(
            @PathVariable Long orderId,
            @RequestHeader("X-User-Id") Long cashierId) {
        ReceiptResponse response = orderReceiptService.generateReceipt(orderId, cashierId);
        return new ResponseEntity<>(ApiResponse.success("Receipt generated successfully", response), HttpStatus.CREATED);
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<ApiResponse<ReceiptResponse>> getReceiptByOrderId(@PathVariable Long orderId) {
        ReceiptResponse response = orderReceiptService.getReceiptByOrderId(orderId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{receiptId}/download")
    public ResponseEntity<byte[]> downloadReceipt(@PathVariable Long receiptId) throws IOException {
        byte[] receiptData = orderReceiptService.downloadReceipt(receiptId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"receipt-" + receiptId + ".pdf\"");
        return new ResponseEntity<>(receiptData, headers, HttpStatus.OK);
    }

    @GetMapping("/{receiptId}/view")
    public ResponseEntity<byte[]> viewReceipt(@PathVariable Long receiptId) throws IOException {
        byte[] receiptData = orderReceiptService.downloadReceipt(receiptId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"receipt-" + receiptId + ".pdf\"");
        return new ResponseEntity<>(receiptData, headers, HttpStatus.OK);
    }
}
