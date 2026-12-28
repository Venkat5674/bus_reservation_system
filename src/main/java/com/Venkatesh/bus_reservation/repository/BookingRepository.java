package com.Venkatesh.bus_reservation.repository;

import com.Venkatesh.bus_reservation.entity.Booking;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends MongoRepository<Booking, String> {

    Optional<Booking> findByPnr(String pnr);

    List<Booking> findByUserIdOrderByBookingTimeDesc(String userId);

    Page<Booking> findByUserIdOrderByBookingTimeDesc(String userId, Pageable pageable);

    List<Booking> findByScheduleIdAndStatus(String scheduleId, String status);

    List<Booking> findByStatusAndHoldExpiresAtBefore(String status, LocalDateTime now);

    Page<Booking> findAllByOrderByBookingTimeDesc(Pageable pageable);

    long countByStatus(String status);
}
