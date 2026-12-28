package com.Venkatesh.bus_reservation.service;

import com.Venkatesh.bus_reservation.dto.BookingResponseDTO;
import com.Venkatesh.bus_reservation.dto.SeatHoldRequestDTO;
import com.Venkatesh.bus_reservation.entity.*;
import com.Venkatesh.bus_reservation.exception.BadRequestException;
import com.Venkatesh.bus_reservation.exception.ConflictException;
import com.Venkatesh.bus_reservation.repository.BookingRepository;
import com.Venkatesh.bus_reservation.repository.PaymentRepository;
import com.Venkatesh.bus_reservation.repository.SeatLockRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private SeatLockRepository seatLockRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private ScheduleService scheduleService;
    @Mock private UserService userService;
    @Mock private HttpsEmailService httpsEmailService;
    @Mock private MongoTemplate mongoTemplate;

    @InjectMocks
    private BookingService bookingService;

    private User sampleUser;
    private Schedule sampleSchedule;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(bookingService, "holdMinutes", 5);
        ReflectionTestUtils.setField(bookingService, "taxRate", 0.05);

        sampleUser = User.builder()
                .id("u-1")
                .name("Passenger One")
                .email("passenger@example.com")
                .role("ROLE_PASSENGER")
                .build();

        sampleSchedule = Schedule.builder()
                .id("sched-1")
                .busId("bus-1")
                .routeId("route-1")
                .busNumber("KA-01-BB-9001")
                .operatorName("Royal Express")
                .busType("AC_SLEEPER")
                .source("Hyderabad")
                .destination("Bangalore")
                .departureTime(LocalDateTime.now().plusDays(2))
                .arrivalTime(LocalDateTime.now().plusDays(2).plusHours(8))
                .totalSeats(40)
                .availableSeats(40)
                .baseFare(25.0)
                .status("SCHEDULED")
                .build();
    }

    @Test
    void holdSeats_Success() {
        when(userService.getByEmailOrThrow("passenger@example.com")).thenReturn(sampleUser);
        when(scheduleService.findEntityById("sched-1")).thenReturn(sampleSchedule);
        when(seatLockRepository.save(any(SeatLock.class))).thenAnswer(inv -> inv.getArgument(0));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingResponseDTO hold = bookingService.holdSeats("passenger@example.com",
                SeatHoldRequestDTO.builder().scheduleId("sched-1").seatNumbers(List.of(4, 5)).build());

        assertNotNull(hold);
        assertEquals("HELD", hold.getStatus());
        assertEquals(List.of(4, 5), hold.getSeatNumbers());
        assertEquals(50.0, hold.getBaseFare());
        assertEquals(2.5, hold.getTaxAmount());
        assertEquals(52.5, hold.getTotalAmount());
        assertNotNull(hold.getHoldExpiresAt());
    }

    @Test
    void holdSeats_InvalidSeatNumber_ThrowsBadRequest() {
        when(userService.getByEmailOrThrow("passenger@example.com")).thenReturn(sampleUser);
        when(scheduleService.findEntityById("sched-1")).thenReturn(sampleSchedule);

        assertThrows(BadRequestException.class, () -> bookingService.holdSeats("passenger@example.com",
                SeatHoldRequestDTO.builder().scheduleId("sched-1").seatNumbers(List.of(99)).build()));
    }

    @Test
    void holdSeats_DuplicateKeyConflict_RollsBackAndThrowsConflict() {
        when(userService.getByEmailOrThrow("passenger@example.com")).thenReturn(sampleUser);
        when(scheduleService.findEntityById("sched-1")).thenReturn(sampleSchedule);
        when(seatLockRepository.save(any(SeatLock.class)))
                .thenAnswer(inv -> inv.getArgument(0))
                .thenThrow(new DuplicateKeyException("Seat locked"));

        assertThrows(ConflictException.class, () -> bookingService.holdSeats("passenger@example.com",
                SeatHoldRequestDTO.builder().scheduleId("sched-1").seatNumbers(List.of(1, 2)).build()));
        verify(seatLockRepository, times(1)).delete(any(SeatLock.class));
    }

    @Test
    void cancelBooking_OtherUser_ThrowsAccessDenied() {
        User other = User.builder().id("u-2").email("other@example.com").build();
        Booking booking = Booking.builder().id("b-1").userId("u-1").status("CONFIRMED").build();

        when(userService.getByEmailOrThrow("other@example.com")).thenReturn(other);
        when(bookingRepository.findById("b-1")).thenReturn(Optional.of(booking));

        assertThrows(AccessDeniedException.class,
                () -> bookingService.cancelBooking("other@example.com", false, "b-1"));
    }
}
