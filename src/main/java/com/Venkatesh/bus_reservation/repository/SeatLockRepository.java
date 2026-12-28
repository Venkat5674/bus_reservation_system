package com.Venkatesh.bus_reservation.repository;

import com.Venkatesh.bus_reservation.entity.SeatLock;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SeatLockRepository extends MongoRepository<SeatLock, String> {

    List<SeatLock> findByScheduleId(String scheduleId);

    Optional<SeatLock> findByScheduleIdAndSeatNumber(String scheduleId, Integer seatNumber);

    List<SeatLock> findByBookingId(String bookingId);

    void deleteByBookingId(String bookingId);

    void deleteByScheduleIdAndSeatNumberAndStatusAndExpiresAtBefore(
            String scheduleId, Integer seatNumber, String status, LocalDateTime now);

    List<SeatLock> findByStatusAndExpiresAtBefore(String status, LocalDateTime now);

    void deleteByStatusAndExpiresAtBefore(String status, LocalDateTime now);
}
