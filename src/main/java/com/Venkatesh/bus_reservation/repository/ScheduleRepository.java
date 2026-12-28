package com.Venkatesh.bus_reservation.repository;

import com.Venkatesh.bus_reservation.entity.Schedule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface ScheduleRepository extends MongoRepository<Schedule, String> {

    Page<Schedule> findBySourceNormalizedAndDestinationNormalizedAndTravelDateAndStatus(
            String sourceNormalized, String destinationNormalized, LocalDate travelDate, String status, Pageable pageable);

    Page<Schedule> findBySourceNormalizedAndDestinationNormalizedAndStatus(
            String sourceNormalized, String destinationNormalized, String status, Pageable pageable);

    List<Schedule> findBySourceNormalizedAndDestinationNormalizedAndStatus(
            String sourceNormalized, String destinationNormalized, String status);

    Page<Schedule> findByStatusOrderByDepartureTimeAsc(String status, Pageable pageable);

    boolean existsByBusIdAndDepartureTime(String busId, LocalDateTime departureTime);

    List<Schedule> findByRouteIdAndStatus(String routeId, String status);
}
