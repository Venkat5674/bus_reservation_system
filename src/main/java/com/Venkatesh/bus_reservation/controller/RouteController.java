package com.Venkatesh.bus_reservation.controller;

import com.Venkatesh.bus_reservation.dto.ApiResponse;
import com.Venkatesh.bus_reservation.dto.PageResponse;
import com.Venkatesh.bus_reservation.dto.RouteRequestDTO;
import com.Venkatesh.bus_reservation.dto.RouteResponseDTO;
import com.Venkatesh.bus_reservation.service.RouteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/routes")
@RequiredArgsConstructor
public class RouteController {

    private final RouteService routeService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<RouteResponseDTO>> createRoute(@RequestBody @Valid RouteRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.<RouteResponseDTO>builder()
                .success(true)
                .message("Route created successfully")
                .data(routeService.createRoute(request))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<RouteResponseDTO>>> getAllRoutes(Pageable pageable) {
        Page<RouteResponseDTO> page = routeService.getAllRoutes(pageable);
        PageResponse<RouteResponseDTO> pageResponse = PageResponse.<RouteResponseDTO>builder()
                .content(page.getContent())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();

        return ResponseEntity.ok(ApiResponse.<PageResponse<RouteResponseDTO>>builder()
                .success(true)
                .data(pageResponse)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RouteResponseDTO>> getRouteById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.<RouteResponseDTO>builder()
                .success(true)
                .data(routeService.getRouteById(id))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<RouteResponseDTO>> updateRoute(
            @PathVariable String id,
            @RequestBody @Valid RouteRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.<RouteResponseDTO>builder()
                .success(true)
                .message("Route updated successfully")
                .data(routeService.updateRoute(id, request))
                .timestamp(LocalDateTime.now())
                .build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteRoute(@PathVariable String id) {
        routeService.deleteRoute(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .success(true)
                .message("Route deleted successfully")
                .timestamp(LocalDateTime.now())
                .build());
    }
}
