package com.Venkatesh.bus_reservation.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Document(collection = "bookings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Booking {

    @Id
    private String id;

    @Indexed(unique = true)
    private String pnr;

    @Indexed
    private String userId;

    @Indexed
    private String scheduleId;

    private String busId;

    private String routeId;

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

    private String status; // HELD, CONFIRMED, CANCELLED, EXPIRED

    private String paymentStatus; // PENDING, PAID, FAILED, REFUNDED

    private String paymentId;

    private Double refundAmount;

    @Indexed
    private LocalDateTime holdExpiresAt;

    private LocalDateTime bookingTime;

    private LocalDateTime confirmedAt;

    private LocalDateTime cancelledAt;
}
