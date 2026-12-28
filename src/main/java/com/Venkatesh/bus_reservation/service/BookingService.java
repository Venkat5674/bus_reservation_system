package com.Venkatesh.bus_reservation.service;

import com.Venkatesh.bus_reservation.dto.BookingResponseDTO;
import com.Venkatesh.bus_reservation.dto.PassengerDetailsRequestDTO;
import com.Venkatesh.bus_reservation.dto.SeatHoldRequestDTO;
import com.Venkatesh.bus_reservation.entity.*;
import com.Venkatesh.bus_reservation.exception.BadRequestException;
import com.Venkatesh.bus_reservation.exception.ConflictException;
import com.Venkatesh.bus_reservation.exception.ResourceNotFoundException;
import com.Venkatesh.bus_reservation.repository.BookingRepository;
import com.Venkatesh.bus_reservation.repository.PaymentRepository;
import com.Venkatesh.bus_reservation.repository.SeatLockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final SeatLockRepository seatLockRepository;
    private final PaymentRepository paymentRepository;
    private final ScheduleService scheduleService;
    private final UserService userService;
    private final HttpsEmailService httpsEmailService;
    private final MongoTemplate mongoTemplate;

    @Value("${app.booking.hold-minutes:5}")
    private int holdMinutes;

    @Value("${app.booking.tax-rate:0.05}")
    private double taxRate;

    public BookingResponseDTO holdSeats(String userEmail, SeatHoldRequestDTO request) {
        User user = userService.getByEmailOrThrow(userEmail);
        Schedule schedule = scheduleService.findEntityById(request.getScheduleId());

        if (!"SCHEDULED".equals(schedule.getStatus())) {
            throw new BadRequestException("This schedule is no longer active for booking");
        }

        List<Integer> seats = request.getSeatNumbers().stream().distinct().sorted().toList();
        if (seats.isEmpty()) {
            throw new BadRequestException("At least one seat must be selected");
        }
        for (Integer seat : seats) {
            if (seat == null || seat < 1 || seat > schedule.getTotalSeats()) {
                throw new BadRequestException("Invalid seat number: " + seat);
            }
        }
        if (schedule.getAvailableSeats() < seats.size()) {
            throw new ConflictException("Not enough seats available on this bus");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusMinutes(holdMinutes);
        String draftBookingId = new org.bson.types.ObjectId().toHexString();
        List<SeatLock> acquiredLocks = new ArrayList<>();

        try {
            for (Integer seat : seats) {
                // Evict expired hold if any before attempting atomic lock creation
                seatLockRepository.deleteByScheduleIdAndSeatNumberAndStatusAndExpiresAtBefore(
                        schedule.getId(), seat, "HELD", now);

                SeatLock lock = SeatLock.builder()
                        .scheduleId(schedule.getId())
                        .seatNumber(seat)
                        .userId(user.getId())
                        .bookingId(draftBookingId)
                        .status("HELD")
                        .expiresAt(expiresAt)
                        .createdAt(now)
                        .build();

                acquiredLocks.add(seatLockRepository.save(lock));
            }
        } catch (DuplicateKeyException ex) {
            // Rollback any partial locks acquired in this request
            acquiredLocks.forEach(seatLockRepository::delete);
            throw new ConflictException("One or more selected seats are already held or booked by another passenger.");
        }

        double base = round2(schedule.getBaseFare() * seats.size());
        double tax = round2(base * taxRate);
        double total = round2(base + tax);

        Booking booking = Booking.builder()
                .id(draftBookingId)
                .pnr(generatePnr())
                .userId(user.getId())
                .scheduleId(schedule.getId())
                .busId(schedule.getBusId())
                .routeId(schedule.getRouteId())
                .busNumber(schedule.getBusNumber())
                .operatorName(schedule.getOperatorName())
                .busType(schedule.getBusType())
                .source(schedule.getSource())
                .destination(schedule.getDestination())
                .departureTime(schedule.getDepartureTime())
                .arrivalTime(schedule.getArrivalTime())
                .seatNumbers(seats)
                .passengers(new ArrayList<>())
                .contactName(user.getName())
                .contactEmail(user.getEmail())
                .contactPhone(user.getPhone())
                .baseFare(base)
                .taxAmount(tax)
                .totalAmount(total)
                .status("HELD")
                .paymentStatus("PENDING")
                .holdExpiresAt(expiresAt)
                .bookingTime(now)
                .build();

        return mapToDTO(bookingRepository.save(booking));
    }

    public BookingResponseDTO updatePassengerDetails(
            String userEmail, String bookingId, PassengerDetailsRequestDTO request) {
        User user = userService.getByEmailOrThrow(userEmail);
        Booking booking = findOwnedBooking(bookingId, user.getId(), false);

        if (!"HELD".equals(booking.getStatus())) {
            throw new BadRequestException("Only held bookings can be updated");
        }
        LocalDateTime now = LocalDateTime.now();
        if (booking.getHoldExpiresAt() == null || !booking.getHoldExpiresAt().isAfter(now)) {
            expireSingleBooking(booking);
            throw new ConflictException("Your 5-minute seat hold has expired. Please select seats again.");
        }

        Set<Integer> heldSeats = new HashSet<>(booking.getSeatNumbers());
        List<PassengerInfo> paxList = new ArrayList<>();
        for (PassengerDetailsRequestDTO.PassengerItemDTO item : request.getPassengers()) {
            if (!heldSeats.contains(item.getSeatNumber())) {
                throw new BadRequestException("Seat " + item.getSeatNumber() + " is not part of this booking hold");
            }
            paxList.add(PassengerInfo.builder()
                    .seatNumber(item.getSeatNumber())
                    .name(item.getName().trim())
                    .age(item.getAge())
                    .gender(item.getGender().trim().toUpperCase())
                    .build());
        }
        if (paxList.size() != heldSeats.size()) {
            throw new BadRequestException("Passenger details must be provided for all selected seats");
        }

        booking.setContactName(request.getContactName().trim());
        booking.setContactEmail(request.getContactEmail().trim().toLowerCase());
        booking.setContactPhone(request.getContactPhone().trim());
        booking.setPassengers(paxList);

        return mapToDTO(bookingRepository.save(booking));
    }

    public BookingResponseDTO getBookingForUser(String userEmail, boolean isAdmin, String bookingId) {
        User user = userService.getByEmailOrThrow(userEmail);
        return mapToDTO(findOwnedBooking(bookingId, user.getId(), isAdmin));
    }

    public Booking findBookingEntityForUser(String userEmail, boolean isAdmin, String bookingId) {
        User user = userService.getByEmailOrThrow(userEmail);
        return findOwnedBooking(bookingId, user.getId(), isAdmin);
    }

    public List<BookingResponseDTO> getMyBookings(String userEmail) {
        User user = userService.getByEmailOrThrow(userEmail);
        return bookingRepository.findByUserIdOrderByBookingTimeDesc(user.getId())
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    public Page<BookingResponseDTO> getAllBookings(Pageable pageable) {
        return bookingRepository.findAllByOrderByBookingTimeDesc(pageable).map(this::mapToDTO);
    }

    public BookingResponseDTO cancelBooking(String userEmail, boolean isAdmin, String bookingId) {
        User user = userService.getByEmailOrThrow(userEmail);
        Booking booking = findOwnedBooking(bookingId, user.getId(), isAdmin);

        if ("CANCELLED".equals(booking.getStatus())) {
            throw new BadRequestException("Booking is already cancelled");
        }
        if ("EXPIRED".equals(booking.getStatus())) {
            throw new BadRequestException("Expired seat hold cannot be cancelled");
        }

        LocalDateTime now = LocalDateTime.now();

        if ("HELD".equals(booking.getStatus())) {
            seatLockRepository.deleteByBookingId(booking.getId());
            booking.setStatus("CANCELLED");
            booking.setRefundAmount(0.0);
            booking.setCancelledAt(now);
            return mapToDTO(bookingRepository.save(booking));
        }

        // CONFIRMED booking cancellation -> release seats & calculate refund
        seatLockRepository.deleteByBookingId(booking.getId());

        int seatCount = booking.getSeatNumbers() != null ? booking.getSeatNumbers().size() : 1;
        Schedule schedule = scheduleService.findEntityById(booking.getScheduleId());
        int maxIncrement = Math.max(0, schedule.getTotalSeats() - schedule.getAvailableSeats());
        int actualIncrement = Math.min(seatCount, maxIncrement);
        if (actualIncrement > 0) {
            mongoTemplate.updateFirst(
                    Query.query(Criteria.where("_id").is(schedule.getId())),
                    new Update().inc("availableSeats", actualIncrement),
                    Schedule.class
            );
        }

        double refundPercent = calculateRefundPercentage(booking.getDepartureTime(), now);
        double paidAmount = booking.getTotalAmount() != null ? booking.getTotalAmount() : 0.0;
        double refundAmount = round2(paidAmount * refundPercent);

        paymentRepository.findFirstByBookingIdAndStatusOrderByCreatedAtDesc(booking.getId(), "SUCCESS")
                .ifPresent(payment -> {
                    payment.setStatus("REFUNDED");
                    payment.setRefundAmount(refundAmount);
                    payment.setRefundRef("RFD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
                    payment.setRefundedAt(now);
                    paymentRepository.save(payment);
                });

        booking.setStatus("CANCELLED");
        booking.setPaymentStatus("REFUNDED");
        booking.setRefundAmount(refundAmount);
        booking.setCancelledAt(now);

        Booking saved = bookingRepository.save(booking);
        httpsEmailService.sendCancellationEmail(saved);
        return mapToDTO(saved);
    }

    // Convenience atomic direct booking for single-step API callers
    public BookingResponseDTO directQuickBook(String userEmail, String scheduleId, Integer seatNumber) {
        BookingResponseDTO hold = holdSeats(userEmail, SeatHoldRequestDTO.builder()
                .scheduleId(scheduleId)
                .seatNumbers(List.of(seatNumber))
                .build());
        Booking booking = bookingRepository.findById(hold.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Held booking not found"));

        LocalDateTime now = LocalDateTime.now();
        List<SeatLock> locks = seatLockRepository.findByBookingId(booking.getId());
        for (SeatLock lock : locks) {
            lock.setStatus("CONFIRMED");
            lock.setExpiresAt(null);
            seatLockRepository.save(lock);
        }

        mongoTemplate.updateFirst(
                Query.query(Criteria.where("_id").is(scheduleId).and("availableSeats").gte(1)),
                new Update().inc("availableSeats", -1),
                Schedule.class
        );

        booking.setStatus("CONFIRMED");
        booking.setPaymentStatus("PAID");
        booking.setConfirmedAt(now);
        booking.setHoldExpiresAt(null);
        return mapToDTO(bookingRepository.save(booking));
    }

    @Scheduled(fixedDelay = 30000)
    public void expireStaleHolds() {
        LocalDateTime now = LocalDateTime.now();
        List<SeatLock> expiredLocks = seatLockRepository.findByStatusAndExpiresAtBefore("HELD", now);
        if (!expiredLocks.isEmpty()) {
            log.info("Releasing {} expired seat lock(s)", expiredLocks.size());
            seatLockRepository.deleteAll(expiredLocks);
        }

        List<Booking> expiredBookings = bookingRepository.findByStatusAndHoldExpiresAtBefore("HELD", now);
        for (Booking booking : expiredBookings) {
            booking.setStatus("EXPIRED");
            bookingRepository.save(booking);
        }
    }

    private void expireSingleBooking(Booking booking) {
        seatLockRepository.deleteByBookingId(booking.getId());
        booking.setStatus("EXPIRED");
        bookingRepository.save(booking);
    }

    public Booking findOwnedBooking(String bookingId, String currentUserId, boolean isAdmin) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        if (!isAdmin && !booking.getUserId().equals(currentUserId)) {
            throw new AccessDeniedException("You are not authorized to access this booking");
        }
        return booking;
    }

    private double calculateRefundPercentage(LocalDateTime departureTime, LocalDateTime cancelTime) {
        if (departureTime == null || !departureTime.isAfter(cancelTime)) {
            return 0.0;
        }
        long hoursLeft = Duration.between(cancelTime, departureTime).toHours();
        if (hoursLeft >= 24) return 1.0;
        if (hoursLeft >= 4) return 0.75;
        return 0.50;
    }

    private String generatePnr() {
        return "BB-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public BookingResponseDTO mapToDTO(Booking b) {
        return BookingResponseDTO.builder()
                .id(b.getId())
                .pnr(b.getPnr())
                .userId(b.getUserId())
                .scheduleId(b.getScheduleId())
                .busId(b.getBusId())
                .busNumber(b.getBusNumber())
                .operatorName(b.getOperatorName())
                .busType(b.getBusType())
                .source(b.getSource())
                .destination(b.getDestination())
                .departureTime(b.getDepartureTime())
                .arrivalTime(b.getArrivalTime())
                .seatNumbers(b.getSeatNumbers())
                .passengers(b.getPassengers())
                .contactName(b.getContactName())
                .contactEmail(b.getContactEmail())
                .contactPhone(b.getContactPhone())
                .baseFare(b.getBaseFare())
                .taxAmount(b.getTaxAmount())
                .totalAmount(b.getTotalAmount())
                .status(b.getStatus())
                .paymentStatus(b.getPaymentStatus())
                .paymentId(b.getPaymentId())
                .refundAmount(b.getRefundAmount())
                .holdExpiresAt(b.getHoldExpiresAt())
                .bookingTime(b.getBookingTime())
                .confirmedAt(b.getConfirmedAt())
                .cancelledAt(b.getCancelledAt())
                .build();
    }
}
