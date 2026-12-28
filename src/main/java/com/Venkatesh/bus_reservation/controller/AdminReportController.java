package com.Venkatesh.bus_reservation.controller;

import com.Venkatesh.bus_reservation.dto.AdminReportDTO;
import com.Venkatesh.bus_reservation.dto.ApiResponse;
import com.Venkatesh.bus_reservation.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminReportController {

    private final ReportService reportService;

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<AdminReportDTO>> getSummaryReport() {
        return ResponseEntity.ok(ApiResponse.<AdminReportDTO>builder()
                .success(true)
                .data(reportService.getAdminSummary())
                .timestamp(LocalDateTime.now())
                .build());
    }
}
