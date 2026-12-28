package com.Venkatesh.bus_reservation.controller;

import com.Venkatesh.bus_reservation.dto.*;
import com.Venkatesh.bus_reservation.service.BookingService;
import com.Venkatesh.bus_reservation.service.ScheduleService;
import com.Venkatesh.bus_reservation.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;
    private final ScheduleService scheduleService;
    private final UserService userService;

    @PostMapping({"/api/holds", "/api/bookings/hold"})
    public ResponseEntity<ApiResponse<BookingResponseDTO>> holdSeats(
            Authentication authentication,
            @RequestBody @Valid SeatHoldRequestDTO request) {
        BookingResponseDTO held = bookingService.holdSeats(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<BookingResponseDTO>builder()
                .success(true)
                .message("Seats held for 5 minutes. Complete passenger details and payment before expiry.")
                .data(held)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @PutMapping("/api/bookings/{id}/passengers")
    public ResponseEntity<ApiResponse<BookingResponseDTO>> updatePassengers(
            Authentication authentication,
            @PathVariable String id,
            @RequestBody @Valid PassengerDetailsRequestDTO request) {
        BookingResponseDTO updated = bookingService.updatePassengerDetails(authentication.getName(), id, request);
        return ResponseEntity.ok(ApiResponse.<BookingResponseDTO>builder()
                .success(true)
                .message("Passenger details saved")
                .data(updated)
                .timestamp(LocalDateTime.now())
                .build());
    }

    // Direct booking endpoint using authenticated principal (IDOR-safe)
    @PostMapping("/api/bookings")
    public ResponseEntity<ApiResponse<BookingResponseDTO>> bookSeat(
            Authentication authentication,
            @RequestParam String busId,
            @RequestParam Integer seatNumber) {
        BookingResponseDTO booking = bookingService.directQuickBook(authentication.getName(), busId, seatNumber);
        return ResponseEntity.ok(ApiResponse.<BookingResponseDTO>builder()
                .success(true)
                .message("Seat booked successfully")
                .data(booking)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @PutMapping("/api/bookings/cancel/{id}")
    public ResponseEntity<ApiResponse<BookingResponseDTO>> cancelBooking(
            Authentication authentication,
            @PathVariable String id) {
        boolean isAdmin = hasAdminRole(authentication);
        BookingResponseDTO cancelled = bookingService.cancelBooking(authentication.getName(), isAdmin, id);
        return ResponseEntity.ok(ApiResponse.<BookingResponseDTO>builder()
                .success(true)
                .message("Booking cancelled successfully. Refund amount: $" + cancelled.getRefundAmount())
                .data(cancelled)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping("/api/bookings/my")
    public ResponseEntity<ApiResponse<List<BookingResponseDTO>>> getMyBookings(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.<List<BookingResponseDTO>>builder()
                .success(true)
                .data(bookingService.getMyBookings(authentication.getName()))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping("/api/bookings/{id}")
    public ResponseEntity<ApiResponse<BookingResponseDTO>> getBookingById(
            Authentication authentication,
            @PathVariable String id) {
        boolean isAdmin = hasAdminRole(authentication);
        return ResponseEntity.ok(ApiResponse.<BookingResponseDTO>builder()
                .success(true)
                .data(bookingService.getBookingForUser(authentication.getName(), isAdmin, id))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping("/api/bookings")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<BookingResponseDTO>>> getAllBookings(Pageable pageable) {
        Page<BookingResponseDTO> page = bookingService.getAllBookings(pageable);
        PageResponse<BookingResponseDTO> pageResponse = PageResponse.<BookingResponseDTO>builder()
                .content(page.getContent())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();

        return ResponseEntity.ok(ApiResponse.<PageResponse<BookingResponseDTO>>builder()
                .success(true)
                .data(pageResponse)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping("/api/bookings/bus/{scheduleId}/booked-seats")
    public ResponseEntity<ApiResponse<List<Integer>>> getBookedSeatsForBus(
            @PathVariable String scheduleId,
            Authentication authentication) {
        String currentUserId = null;
        if (authentication != null && authentication.isAuthenticated()) {
            try {
                currentUserId = userService.getByEmailOrThrow(authentication.getName()).getId();
            } catch (Exception ignored) {
            }
        }
        SeatMapResponseDTO seatMap = scheduleService.getSeatMap(scheduleId, currentUserId);
        List<Integer> unavailable = new ArrayList<>();
        unavailable.addAll(seatMap.getConfirmedSeats());
        unavailable.addAll(seatMap.getHeldSeats());
        return ResponseEntity.ok(ApiResponse.<List<Integer>>builder()
                .success(true)
                .data(unavailable)
                .timestamp(LocalDateTime.now())
                .build());
    }

    private boolean hasAdminRole(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
