package com.Venkatesh.bus_reservation.controller;

import com.Venkatesh.bus_reservation.dto.*;
import com.Venkatesh.bus_reservation.service.ScheduleService;
import com.Venkatesh.bus_reservation.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;
    private final UserService userService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ScheduleResponseDTO>> createSchedule(@RequestBody @Valid ScheduleRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.<ScheduleResponseDTO>builder()
                .success(true)
                .message("Schedule created successfully")
                .data(scheduleService.createSchedule(request))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ScheduleResponseDTO>>> getAllSchedules(Pageable pageable) {
        Page<ScheduleResponseDTO> page = scheduleService.getAllSchedules(pageable);
        return ResponseEntity.ok(ApiResponse.<PageResponse<ScheduleResponseDTO>>builder()
                .success(true)
                .data(toPageResponse(page))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<PageResponse<ScheduleResponseDTO>>> searchSchedules(
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String destination,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate travelDate,
            @RequestParam(required = false) String busType,
            @RequestParam(required = false, defaultValue = "departureAsc") String sortBy,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Page<ScheduleResponseDTO> results = scheduleService.searchSchedules(
                source, destination, travelDate, busType, sortBy, PageRequest.of(page, size));

        return ResponseEntity.ok(ApiResponse.<PageResponse<ScheduleResponseDTO>>builder()
                .success(true)
                .data(toPageResponse(results))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ScheduleResponseDTO>> getScheduleById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.<ScheduleResponseDTO>builder()
                .success(true)
                .data(scheduleService.getScheduleById(id))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping("/{id}/seats")
    public ResponseEntity<ApiResponse<SeatMapResponseDTO>> getSeatMap(
            @PathVariable String id,
            Authentication authentication) {
        String currentUserId = null;
        if (authentication != null && authentication.isAuthenticated()) {
            try {
                currentUserId = userService.getByEmailOrThrow(authentication.getName()).getId();
            } catch (Exception ignored) {
            }
        }

        return ResponseEntity.ok(ApiResponse.<SeatMapResponseDTO>builder()
                .success(true)
                .data(scheduleService.getSeatMap(id, currentUserId))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ScheduleResponseDTO>> updateSchedule(
            @PathVariable String id,
            @RequestBody @Valid ScheduleRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.<ScheduleResponseDTO>builder()
                .success(true)
                .message("Schedule updated successfully")
                .data(scheduleService.updateSchedule(id, request))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteSchedule(@PathVariable String id) {
        scheduleService.deleteSchedule(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .success(true)
                .message("Schedule cancelled successfully")
                .timestamp(LocalDateTime.now())
                .build());
    }

    private PageResponse<ScheduleResponseDTO> toPageResponse(Page<ScheduleResponseDTO> page) {
        return PageResponse.<ScheduleResponseDTO>builder()
                .content(page.getContent())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }
}
