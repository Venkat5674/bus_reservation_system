package com.Venkatesh.bus_reservation.repository;

import com.Venkatesh.bus_reservation.entity.Payment;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends MongoRepository<Payment, String> {

    Optional<Payment> findFirstByBookingIdAndStatusOrderByCreatedAtDesc(String bookingId, String status);

    List<Payment> findByBookingId(String bookingId);

    Optional<Payment> findByTransactionRef(String transactionRef);

    List<Payment> findByUserIdOrderByCreatedAtDesc(String userId);

    List<Payment> findByStatus(String status);
}
