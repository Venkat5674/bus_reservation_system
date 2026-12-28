package com.Venkatesh.bus_reservation.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PaymentResponseDTO {
    private String id;
    private String bookingId;
    private String transactionRef;
    private Double amount;
    private String currency;
    private String paymentMethod;
    private String maskedAccount;
    private String status;
    private String failureReason;
    private Double refundAmount;
    private String refundRef;
    private LocalDateTime createdAt;
    private LocalDateTime refundedAt;
}
