package com.Venkatesh.bus_reservation.controller;

import com.Venkatesh.bus_reservation.dto.ApiResponse;
import com.Venkatesh.bus_reservation.dto.PaymentRequestDTO;
import com.Venkatesh.bus_reservation.dto.PaymentResponseDTO;
import com.Venkatesh.bus_reservation.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/process")
    public ResponseEntity<ApiResponse<PaymentResponseDTO>> processPayment(
            Authentication authentication,
            @RequestBody @Valid PaymentRequestDTO request) {
        PaymentResponseDTO result = paymentService.processTestPayment(authentication.getName(), request);

        if ("FAILED".equals(result.getStatus())) {
            return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body(ApiResponse.<PaymentResponseDTO>builder()
                    .success(false)
                    .message(result.getFailureReason())
                    .data(result)
                    .timestamp(LocalDateTime.now())
                    .build());
        }

        return ResponseEntity.ok(ApiResponse.<PaymentResponseDTO>builder()
                .success(true)
                .message("Payment successful and ticket confirmed!")
                .data(result)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<PaymentResponseDTO>>> getMyPayments(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.<List<PaymentResponseDTO>>builder()
                .success(true)
                .data(paymentService.getMyPayments(authentication.getName()))
                .timestamp(LocalDateTime.now())
                .build());
    }
}
