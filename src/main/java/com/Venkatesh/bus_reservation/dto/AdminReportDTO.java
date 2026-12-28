package com.Venkatesh.bus_reservation.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AdminReportDTO {
    private long totalUsers;
    private long totalBuses;
    private long totalRoutes;
    private long totalSchedules;
    private long totalBookings;
    private long confirmedBookings;
    private long cancelledBookings;
    private long heldBookings;
    private double totalRevenue;
    private double totalRefunded;
    private double netRevenue;
    private double averageOccupancyPercent;
    private List<RoutePerformanceDTO> topRoutes;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RoutePerformanceDTO {
        private String route;
        private long bookingsCount;
        private double revenue;
    }
}
