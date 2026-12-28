package com.Venkatesh.bus_reservation.controller;

import com.Venkatesh.bus_reservation.dto.*;
import com.Venkatesh.bus_reservation.service.BusService;
import com.Venkatesh.bus_reservation.service.ScheduleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/buses")
@RequiredArgsConstructor
public class BusController {

    private final BusService busService;
    private final ScheduleService scheduleService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<BusResponseDTO>> createBus(@RequestBody @Valid BusRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.<BusResponseDTO>builder()
                .success(true)
                .message("Bus added successfully")
                .data(busService.createBus(request))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<BusResponseDTO>>> getAllBuses(Pageable pageable) {
        Page<BusResponseDTO> busPage = busService.getAllBuses(pageable);
        PageResponse<BusResponseDTO> pageResponse = PageResponse.<BusResponseDTO>builder()
                .content(busPage.getContent())
                .pageNumber(busPage.getNumber())
                .pageSize(busPage.getSize())
                .totalElements(busPage.getTotalElements())
                .totalPages(busPage.getTotalPages())
                .last(busPage.isLast())
                .build();

        return ResponseEntity.ok(ApiResponse.<PageResponse<BusResponseDTO>>builder()
                .success(true)
                .data(pageResponse)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BusResponseDTO>> getBusById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.<BusResponseDTO>builder()
                .success(true)
                .data(busService.getBusById(id))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<BusResponseDTO>> updateBus(
            @PathVariable String id,
            @RequestBody @Valid BusRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.<BusResponseDTO>builder()
                .success(true)
                .message("Bus updated successfully")
                .data(busService.updateBus(id, request))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteBus(@PathVariable String id) {
        busService.deleteBus(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .success(true)
                .message("Bus deleted successfully")
                .timestamp(LocalDateTime.now())
                .build());
    }

    // Convenience backward-compatible endpoint delegating to schedule search
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<ScheduleResponseDTO>>> searchBus(
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String destination) {
        Page<ScheduleResponseDTO> page = scheduleService.searchSchedules(
                source, destination, null, null, "departureAsc", Pageable.unpaged());
        return ResponseEntity.ok(ApiResponse.<List<ScheduleResponseDTO>>builder()
                .success(true)
                .data(page.getContent())
                .timestamp(LocalDateTime.now())
                .build());
    }
}
