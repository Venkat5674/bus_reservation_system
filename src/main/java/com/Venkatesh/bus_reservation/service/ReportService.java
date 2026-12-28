package com.Venkatesh.bus_reservation.service;

import com.Venkatesh.bus_reservation.dto.AdminReportDTO;
import com.Venkatesh.bus_reservation.entity.Booking;
import com.Venkatesh.bus_reservation.entity.Schedule;
import com.Venkatesh.bus_reservation.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final UserRepository userRepository;
    private final BusRepository busRepository;
    private final RouteRepository routeRepository;
    private final ScheduleRepository scheduleRepository;
    private final BookingRepository bookingRepository;

    public AdminReportDTO getAdminSummary() {
        long totalUsers = userRepository.count();
        long totalBuses = busRepository.count();
        long totalRoutes = routeRepository.count();
        List<Schedule> schedules = scheduleRepository.findAll();

        List<Booking> allBookings = bookingRepository.findAll();
        long confirmed = 0;
        long cancelled = 0;
        long held = 0;
        double revenue = 0.0;
        double refunded = 0.0;

        Map<String, long[]> routeCounts = new HashMap<>();
        Map<String, Double> routeRevenue = new HashMap<>();

        for (Booking b : allBookings) {
            if ("CONFIRMED".equals(b.getStatus())) {
                confirmed++;
                double amt = b.getTotalAmount() != null ? b.getTotalAmount() : 0.0;
                revenue += amt;
                String routeKey = b.getSource() + " -> " + b.getDestination();
                routeCounts.computeIfAbsent(routeKey, k -> new long[1])[0]++;
                routeRevenue.merge(routeKey, amt, Double::sum);
            } else if ("CANCELLED".equals(b.getStatus())) {
                cancelled++;
                double amt = b.getTotalAmount() != null ? b.getTotalAmount() : 0.0;
                double ref = b.getRefundAmount() != null ? b.getRefundAmount() : 0.0;
                revenue += amt;
                refunded += ref;
            } else if ("HELD".equals(b.getStatus())) {
                held++;
            }
        }

        int totalCapacity = 0;
        int bookedSeats = 0;
        for (Schedule s : schedules) {
            if ("SCHEDULED".equals(s.getStatus())) {
                int ts = s.getTotalSeats() != null ? s.getTotalSeats() : 0;
                int av = s.getAvailableSeats() != null ? s.getAvailableSeats() : 0;
                totalCapacity += ts;
                bookedSeats += Math.max(0, ts - av);
            }
        }

        double occupancy = totalCapacity > 0 ? Math.round(((double) bookedSeats / totalCapacity) * 1000.0) / 10.0 : 0.0;

        List<AdminReportDTO.RoutePerformanceDTO> topRoutes = routeCounts.entrySet().stream()
                .map(e -> AdminReportDTO.RoutePerformanceDTO.builder()
                        .route(e.getKey())
                        .bookingsCount(e.getValue()[0])
                        .revenue(Math.round(routeRevenue.getOrDefault(e.getKey(), 0.0) * 100.0) / 100.0)
                        .build())
                .sorted(Comparator.comparingLong(AdminReportDTO.RoutePerformanceDTO::getBookingsCount).reversed())
                .limit(5)
                .toList();

        return AdminReportDTO.builder()
                .totalUsers(totalUsers)
                .totalBuses(totalBuses)
                .totalRoutes(totalRoutes)
                .totalSchedules(schedules.size())
                .totalBookings(allBookings.size())
                .confirmedBookings(confirmed)
                .cancelledBookings(cancelled)
                .heldBookings(held)
                .totalRevenue(Math.round(revenue * 100.0) / 100.0)
                .totalRefunded(Math.round(refunded * 100.0) / 100.0)
                .netRevenue(Math.round((revenue - refunded) * 100.0) / 100.0)
                .averageOccupancyPercent(occupancy)
                .topRoutes(topRoutes)
                .build();
    }
}
