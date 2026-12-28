package com.Venkatesh.bus_reservation.integration;

import com.Venkatesh.bus_reservation.MongoTestSupport;
import com.Venkatesh.bus_reservation.dto.*;
import com.Venkatesh.bus_reservation.entity.SeatLock;
import com.Venkatesh.bus_reservation.entity.User;
import com.Venkatesh.bus_reservation.exception.ConflictException;
import com.Venkatesh.bus_reservation.repository.*;
import com.Venkatesh.bus_reservation.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class BookingConcurrencyIntegrationTest extends MongoTestSupport {

    @Autowired private UserRepository userRepository;
    @Autowired private BusRepository busRepository;
    @Autowired private RouteRepository routeRepository;
    @Autowired private ScheduleRepository scheduleRepository;
    @Autowired private SeatLockRepository seatLockRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private BusService busService;
    @Autowired private RouteService routeService;
    @Autowired private ScheduleService scheduleService;
    @Autowired private BookingService bookingService;
    @Autowired private PaymentService paymentService;
    @Autowired private TicketPdfService ticketPdfService;
    @Autowired private PasswordEncoder passwordEncoder;

    private String scheduleId;

    @BeforeEach
    void setup() {
        seatLockRepository.deleteAll();
        bookingRepository.deleteAll();
        paymentRepository.deleteAll();
        scheduleRepository.deleteAll();
        routeRepository.deleteAll();
        busRepository.deleteAll();
        userRepository.deleteAll();

        for (int i = 1; i <= 10; i++) {
            userRepository.save(User.builder()
                    .name("User " + i)
                    .email("concurrent" + i + "@example.com")
                    .password(passwordEncoder.encode("Pass@123"))
                    .role("ROLE_PASSENGER")
                    .createdAt(LocalDateTime.now())
                    .build());
        }

        BusResponseDTO bus = busService.createBus(BusRequestDTO.builder()
                .busNumber("TEST-CONC-01")
                .operatorName("Concurrency Express")
                .busType("AC_SLEEPER")
                .totalSeats(40)
                .build());

        RouteResponseDTO route = routeService.createRoute(RouteRequestDTO.builder()
                .source("Hyderabad")
                .destination("Bangalore")
                .distanceKm(575)
                .estimatedDurationMinutes(480)
                .build());

        ScheduleResponseDTO schedule = scheduleService.createSchedule(ScheduleRequestDTO.builder()
                .busId(bus.getId())
                .routeId(route.getId())
                .departureTime(LocalDateTime.now().plusDays(2))
                .arrivalTime(LocalDateTime.now().plusDays(2).plusHours(8))
                .baseFare(30.0)
                .build());
        this.scheduleId = schedule.getId();
    }

    @Test
    void concurrentSeatHold_TenThreadsSameSeat_ExactlyOneWins() throws InterruptedException {
        int threads = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 1; i <= threads; i++) {
            final String email = "concurrent" + i + "@example.com";
            futures.add(executor.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    bookingService.holdSeats(email, SeatHoldRequestDTO.builder()
                            .scheduleId(scheduleId)
                            .seatNumbers(List.of(7))
                            .build());
                    successCount.incrementAndGet();
                } catch (ConflictException ex) {
                    conflictCount.incrementAndGet();
                } catch (Exception ex) {
                    conflictCount.incrementAndGet();
                }
            }));
        }

        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();

        for (Future<?> f : futures) {
            try {
                f.get(10, TimeUnit.SECONDS);
            } catch (ExecutionException ignored) {
            } catch (TimeoutException e) {
                fail("Timed out waiting for thread");
            }
        }
        executor.shutdown();

        assertEquals(1, successCount.get(), "Exactly ONE thread must win the lock for seat #7");
        assertEquals(9, conflictCount.get(), "The remaining 9 threads must fail with conflict");
        assertEquals(1, seatLockRepository.findByScheduleId(scheduleId).size());
    }

    @Test
    void fullBookingLifecycle_HoldPassengersPaymentPdfCancelAndRecycle() {
        String email1 = "concurrent1@example.com";
        String email2 = "concurrent2@example.com";

        // 1. Hold seat 12
        BookingResponseDTO hold = bookingService.holdSeats(email1, SeatHoldRequestDTO.builder()
                .scheduleId(scheduleId)
                .seatNumbers(List.of(12))
                .build());
        assertEquals("HELD", hold.getStatus());

        // 2. Save passenger details
        BookingResponseDTO updated = bookingService.updatePassengerDetails(email1, hold.getId(),
                PassengerDetailsRequestDTO.builder()
                        .contactName("Venkatesh")
                        .contactEmail(email1)
                        .contactPhone("+919876543210")
                        .passengers(List.of(PassengerDetailsRequestDTO.PassengerItemDTO.builder()
                                .seatNumber(12)
                                .name("Venkatesh")
                                .age(26)
                                .gender("MALE")
                                .build()))
                        .build());
        assertEquals(1, updated.getPassengers().size());

        // 3. Process test-mode payment failure first -> booking stays HELD
        PaymentResponseDTO failedPay = paymentService.processTestPayment(email1, PaymentRequestDTO.builder()
                .bookingId(hold.getId())
                .paymentMethod("CARD")
                .accountReference("4000000000000002")
                .simulateFailure(true)
                .build());
        assertEquals("FAILED", failedPay.getStatus());

        // 4. Process valid test-mode payment -> CONFIRMED & PAID
        PaymentResponseDTO paid = paymentService.processTestPayment(email1, PaymentRequestDTO.builder()
                .bookingId(hold.getId())
                .paymentMethod("UPI")
                .accountReference("venkatesh@okaxis")
                .build());
        assertEquals("SUCCESS", paid.getStatus());

        BookingResponseDTO confirmed = bookingService.getBookingForUser(email1, false, hold.getId());
        assertEquals("CONFIRMED", confirmed.getStatus());
        assertEquals(39, scheduleService.findEntityById(scheduleId).getAvailableSeats());

        // 5. Generate E-Ticket PDF in memory
        var bookingEntity = bookingService.findBookingEntityForUser(email1, false, hold.getId());
        byte[] pdfBytes = ticketPdfService.generateTicketPdf(bookingEntity);
        assertTrue(pdfBytes.length > 500, "Generated PDF should have content");

        // 6. Cancel -> 100% refund (>24h away), availableSeats restored to 40, seat 12 recycled
        BookingResponseDTO cancelled = bookingService.cancelBooking(email1, false, hold.getId());
        assertEquals("CANCELLED", cancelled.getStatus());
        assertEquals("REFUNDED", cancelled.getPaymentStatus());
        assertEquals(confirmed.getTotalAmount(), cancelled.getRefundAmount());
        assertEquals(40, scheduleService.findEntityById(scheduleId).getAvailableSeats());

        // 7. User 2 can now hold and book seat 12
        BookingResponseDTO recycledHold = bookingService.holdSeats(email2, SeatHoldRequestDTO.builder()
                .scheduleId(scheduleId)
                .seatNumbers(List.of(12))
                .build());
        assertEquals("HELD", recycledHold.getStatus());
    }

    @Test
    void expiredSeatHold_IsSweptAndSeatBecomesAvailable() {
        String email1 = "concurrent1@example.com";
        String email2 = "concurrent2@example.com";

        BookingResponseDTO hold = bookingService.holdSeats(email1, SeatHoldRequestDTO.builder()
                .scheduleId(scheduleId)
                .seatNumbers(List.of(15))
                .build());

        // Force lock & booking expiry into the past
        SeatLock lock = seatLockRepository.findByScheduleIdAndSeatNumber(scheduleId, 15).orElseThrow();
        lock.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        seatLockRepository.save(lock);

        var booking = bookingRepository.findById(hold.getId()).orElseThrow();
        booking.setHoldExpiresAt(LocalDateTime.now().minusMinutes(1));
        bookingRepository.save(booking);

        bookingService.expireStaleHolds();

        assertEquals("EXPIRED", bookingRepository.findById(hold.getId()).orElseThrow().getStatus());
        assertTrue(seatLockRepository.findByScheduleIdAndSeatNumber(scheduleId, 15).isEmpty());

        BookingResponseDTO user2Hold = bookingService.holdSeats(email2, SeatHoldRequestDTO.builder()
                .scheduleId(scheduleId)
                .seatNumbers(List.of(15))
                .build());
        assertEquals("HELD", user2Hold.getStatus());
    }
}
