package com.Venkatesh.bus_reservation.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PaymentRequestDTO {

    @NotBlank(message = "Booking ID is required")
    private String bookingId;

    @NotBlank(message = "Payment method is required")
    private String paymentMethod; // CARD, UPI, NETBANKING, WALLET

    private String accountReference; // e.g., card last 4 digits or UPI ID

    private boolean simulateFailure;
}
