package com.Venkatesh.bus_reservation.dto;

import com.Venkatesh.bus_reservation.entity.PassengerInfo;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BookingResponseDTO {
    private String id;
    private String pnr;
    private String userId;
    private String scheduleId;
    private String busId;
    private String busNumber;
    private String operatorName;
    private String busType;
    private String source;
    private String destination;
    private LocalDateTime departureTime;
    private LocalDateTime arrivalTime;
    private List<Integer> seatNumbers;
    private List<PassengerInfo> passengers;
    private String contactName;
    private String contactEmail;
    private String contactPhone;
    private Double baseFare;
    private Double taxAmount;
    private Double totalAmount;
    private String status;
    private String paymentStatus;
    private String paymentId;
    private Double refundAmount;
    private LocalDateTime holdExpiresAt;
    private LocalDateTime bookingTime;
    private LocalDateTime confirmedAt;
    private LocalDateTime cancelledAt;
}
