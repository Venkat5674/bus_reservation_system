package com.Venkatesh.bus_reservation.service;

import com.Venkatesh.bus_reservation.dto.PaymentRequestDTO;
import com.Venkatesh.bus_reservation.dto.PaymentResponseDTO;
import com.Venkatesh.bus_reservation.entity.*;
import com.Venkatesh.bus_reservation.exception.BadRequestException;
import com.Venkatesh.bus_reservation.exception.ConflictException;
import com.Venkatesh.bus_reservation.repository.BookingRepository;
import com.Venkatesh.bus_reservation.repository.PaymentRepository;
import com.Venkatesh.bus_reservation.repository.SeatLockRepository;
import com.mongodb.client.result.UpdateResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final BookingService bookingService;
    private final BookingRepository bookingRepository;
    private final SeatLockRepository seatLockRepository;
    private final PaymentRepository paymentRepository;
    private final UserService userService;
    private final HttpsEmailService httpsEmailService;
    private final MongoTemplate mongoTemplate;

    public PaymentResponseDTO processTestPayment(String userEmail, PaymentRequestDTO request) {
        User user = userService.getByEmailOrThrow(userEmail);
        Booking booking = bookingService.findOwnedBooking(request.getBookingId(), user.getId(), false);

        if ("CONFIRMED".equals(booking.getStatus()) && "PAID".equals(booking.getPaymentStatus())) {
            throw new ConflictException("Booking is already paid and confirmed");
        }
        if (!"HELD".equals(booking.getStatus())) {
            throw new BadRequestException("Booking is in invalid state (" + booking.getStatus() + ") for payment");
        }

        LocalDateTime now = LocalDateTime.now();
        if (booking.getHoldExpiresAt() == null || !booking.getHoldExpiresAt().isAfter(now)) {
            seatLockRepository.deleteByBookingId(booking.getId());
            booking.setStatus("EXPIRED");
            bookingRepository.save(booking);
            throw new ConflictException("Your 5-minute seat hold expired before payment. Please re-select your seats.");
        }

        String method = request.getPaymentMethod().trim().toUpperCase();
        String maskedAccount = maskAccount(method, request.getAccountReference());

        String normalizedRef = request.getAccountReference() != null
                ? request.getAccountReference().replaceAll("\\s+", "")
                : "";
        boolean forceFail = request.isSimulateFailure()
                || "4000000000000002".equals(normalizedRef);

        if (forceFail) {
            Payment failed = paymentRepository.save(Payment.builder()
                    .bookingId(booking.getId())
                    .userId(user.getId())
                    .transactionRef("TXN-FAIL-" + shortUuid())
                    .amount(booking.getTotalAmount())
                    .currency("USD")
                    .paymentMethod(method)
                    .maskedAccount(maskedAccount)
                    .status("FAILED")
                    .failureReason("Test gateway declined transaction. Verify details or try another method.")
                    .createdAt(now)
                    .build());

            booking.setPaymentStatus("FAILED");
            bookingRepository.save(booking);
            return mapToDTO(failed);
        }

        // Atomically promote all HELD locks belonging to this booking to CONFIRMED
        List<Integer> seats = booking.getSeatNumbers();
        List<SeatLock> confirmedLocks = new ArrayList<>();
        for (Integer seat : seats) {
            SeatLock upgraded = mongoTemplate.findAndModify(
                    Query.query(Criteria.where("scheduleId").is(booking.getScheduleId())
                            .and("seatNumber").is(seat)
                            .and("bookingId").is(booking.getId())
                            .and("userId").is(user.getId())
                            .and("status").is("HELD")
                            .and("expiresAt").gt(now)),
                    new Update().set("status", "CONFIRMED").set("expiresAt", null),
                    FindAndModifyOptions.options().returnNew(true),
                    SeatLock.class
            );
            if (upgraded == null) {
                // Rollback locks already promoted in this loop back to HELD (only if not yet confirmed)
                for (SeatLock cl : confirmedLocks) {
                    cl.setStatus("HELD");
                    cl.setExpiresAt(booking.getHoldExpiresAt());
                    seatLockRepository.save(cl);
                }
                throw new ConflictException("Seat " + seat + " hold expired or is no longer reserved for you.");
            }
            confirmedLocks.add(upgraded);
        }

        // Atomically decrement availableSeats on Schedule
        UpdateResult decResult = mongoTemplate.updateFirst(
                Query.query(Criteria.where("_id").is(booking.getScheduleId()).and("availableSeats").gte(seats.size())),
                new Update().inc("availableSeats", -seats.size()),
                Schedule.class
        );
        if (decResult.getModifiedCount() == 0) {
            seatLockRepository.deleteByBookingId(booking.getId());
            throw new ConflictException("Schedule no longer has sufficient available seats.");
        }

        Payment payment = paymentRepository.save(Payment.builder()
                .bookingId(booking.getId())
                .userId(user.getId())
                .transactionRef("TXN-" + shortUuid())
                .amount(booking.getTotalAmount())
                .currency("USD")
                .paymentMethod(method)
                .maskedAccount(maskedAccount)
                .status("SUCCESS")
                .createdAt(now)
                .build());

        booking.setStatus("CONFIRMED");
        booking.setPaymentStatus("PAID");
        booking.setPaymentId(payment.getId());
        booking.setConfirmedAt(now);
        booking.setHoldExpiresAt(null);

        Booking confirmed = bookingRepository.save(booking);
        httpsEmailService.sendBookingConfirmation(confirmed);
        log.info("Booking {} (PNR {}) confirmed with payment {}", confirmed.getId(), confirmed.getPnr(), payment.getTransactionRef());

        return mapToDTO(payment);
    }

    public List<PaymentResponseDTO> getMyPayments(String userEmail) {
        User user = userService.getByEmailOrThrow(userEmail);
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream().map(this::mapToDTO).toList();
    }

    private String maskAccount(String method, String ref) {
        if (ref == null || ref.isBlank()) {
            return method + " (Test Mode)";
        }
        String trimmed = ref.trim();
        if ("CARD".equals(method) && trimmed.length() >= 4) {
            return "**** **** **** " + trimmed.substring(trimmed.length() - 4);
        }
        return trimmed;
    }

    private String shortUuid() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
    }

    public PaymentResponseDTO mapToDTO(Payment p) {
        return PaymentResponseDTO.builder()
                .id(p.getId())
                .bookingId(p.getBookingId())
                .transactionRef(p.getTransactionRef())
                .amount(p.getAmount())
                .currency(p.getCurrency())
                .paymentMethod(p.getPaymentMethod())
                .maskedAccount(p.getMaskedAccount())
                .status(p.getStatus())
                .failureReason(p.getFailureReason())
                .refundAmount(p.getRefundAmount())
                .refundRef(p.getRefundRef())
                .createdAt(p.getCreatedAt())
                .refundedAt(p.getRefundedAt())
                .build();
    }
}
