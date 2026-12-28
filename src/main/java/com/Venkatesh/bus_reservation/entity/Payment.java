package com.Venkatesh.bus_reservation.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment {

    @Id
    private String id;

    @Indexed
    private String bookingId;

    @Indexed
    private String userId;

    @Indexed(unique = true)
    private String transactionRef;

    private Double amount;

    @Builder.Default
    private String currency = "USD";

    private String paymentMethod; // CARD, UPI, NETBANKING, WALLET

    private String maskedAccount;

    private String status; // SUCCESS, FAILED, REFUNDED

    private String failureReason;

    private Double refundAmount;

    private String refundRef;

    private LocalDateTime createdAt;

    private LocalDateTime refundedAt;
}
