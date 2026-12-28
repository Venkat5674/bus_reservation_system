package com.Venkatesh.bus_reservation.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "seat_locks")
@CompoundIndex(name = "uniq_schedule_seat", def = "{'scheduleId': 1, 'seatNumber': 1}", unique = true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SeatLock {

    @Id
    private String id;

    @Indexed
    private String scheduleId;

    private Integer seatNumber;

    @Indexed
    private String userId;

    private String bookingId;

    private String status; // HELD, CONFIRMED

    @Indexed
    private LocalDateTime expiresAt; // null when CONFIRMED

    private LocalDateTime createdAt;
}
