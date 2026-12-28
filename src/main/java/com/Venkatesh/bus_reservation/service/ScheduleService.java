package com.Venkatesh.bus_reservation.service;

import com.Venkatesh.bus_reservation.dto.ScheduleRequestDTO;
import com.Venkatesh.bus_reservation.dto.ScheduleResponseDTO;
import com.Venkatesh.bus_reservation.dto.SeatMapResponseDTO;
import com.Venkatesh.bus_reservation.entity.Bus;
import com.Venkatesh.bus_reservation.entity.Route;
import com.Venkatesh.bus_reservation.entity.Schedule;
import com.Venkatesh.bus_reservation.entity.SeatLock;
import com.Venkatesh.bus_reservation.exception.BadRequestException;
import com.Venkatesh.bus_reservation.exception.ConflictException;
import com.Venkatesh.bus_reservation.exception.ResourceNotFoundException;
import com.Venkatesh.bus_reservation.repository.ScheduleRepository;
import com.Venkatesh.bus_reservation.repository.SeatLockRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final BusService busService;
    private final RouteService routeService;
    private final SeatLockRepository seatLockRepository;
    private final MongoTemplate mongoTemplate;

    @Value("${app.booking.hold-minutes:5}")
    private int holdMinutes;

    @Value("${app.booking.tax-rate:0.05}")
    private double taxRate;

    public ScheduleResponseDTO createSchedule(ScheduleRequestDTO request) {
        if (!request.getArrivalTime().isAfter(request.getDepartureTime())) {
            throw new BadRequestException("Arrival time must be after departure time");
        }

        Bus bus = busService.findEntityById(request.getBusId());
        Route route = routeService.findEntityById(request.getRouteId());

        if (scheduleRepository.existsByBusIdAndDepartureTime(bus.getId(), request.getDepartureTime())) {
            throw new ConflictException("Bus " + bus.getBusNumber() + " already has a schedule at that departure time");
        }

        Schedule schedule = Schedule.builder()
                .busId(bus.getId())
                .routeId(route.getId())
                .busNumber(bus.getBusNumber())
                .operatorName(bus.getOperatorName())
                .busType(bus.getBusType())
                .source(route.getSource())
                .destination(route.getDestination())
                .sourceNormalized(route.getSourceNormalized())
                .destinationNormalized(route.getDestinationNormalized())
                .departureTime(request.getDepartureTime())
                .arrivalTime(request.getArrivalTime())
                .travelDate(request.getDepartureTime().toLocalDate())
                .baseFare(request.getBaseFare())
                .totalSeats(bus.getTotalSeats())
                .availableSeats(bus.getTotalSeats())
                .amenities(bus.getAmenities())
                .stops(route.getStops())
                .sourceLat(route.getSourceLat())
                .sourceLng(route.getSourceLng())
                .destLat(route.getDestLat())
                .destLng(route.getDestLng())
                .status("SCHEDULED")
                .createdAt(LocalDateTime.now())
                .build();

        return mapToDTO(scheduleRepository.save(schedule));
    }

    public Page<ScheduleResponseDTO> searchSchedules(
            String source,
            String destination,
            LocalDate travelDate,
            String busType,
            String sortBy,
            Pageable pageable) {

        Query query = new Query();
        query.addCriteria(Criteria.where("status").is("SCHEDULED"));

        if (source != null && !source.isBlank()) {
            query.addCriteria(Criteria.where("sourceNormalized").regex(Pattern.quote(source.trim().toLowerCase())));
        }
        if (destination != null && !destination.isBlank()) {
            query.addCriteria(Criteria.where("destinationNormalized").regex(Pattern.quote(destination.trim().toLowerCase())));
        }
        if (travelDate != null) {
            query.addCriteria(Criteria.where("travelDate").is(travelDate));
        }
        if (busType != null && !busType.isBlank() && !"ALL".equalsIgnoreCase(busType)) {
            query.addCriteria(Criteria.where("busType").is(busType.trim().toUpperCase()));
        }

        Sort sort = switch (sortBy != null ? sortBy : "") {
            case "priceAsc" -> Sort.by(Sort.Direction.ASC, "baseFare");
            case "priceDesc" -> Sort.by(Sort.Direction.DESC, "baseFare");
            case "seatsDesc" -> Sort.by(Sort.Direction.DESC, "availableSeats");
            default -> Sort.by(Sort.Direction.ASC, "departureTime");
        };

        long total = mongoTemplate.count(query, Schedule.class);
        query.with(sort).with(pageable);
        List<Schedule> results = mongoTemplate.find(query, Schedule.class);

        List<ScheduleResponseDTO> dtos = results.stream().map(this::mapToDTO).toList();
        return new PageImpl<>(dtos, pageable, total);
    }

    public Page<ScheduleResponseDTO> getAllSchedules(Pageable pageable) {
        return scheduleRepository.findByStatusOrderByDepartureTimeAsc("SCHEDULED", pageable)
                .map(this::mapToDTO);
    }

    public ScheduleResponseDTO getScheduleById(String id) {
        return mapToDTO(findEntityById(id));
    }

    public ScheduleResponseDTO updateSchedule(String id, ScheduleRequestDTO request) {
        Schedule schedule = findEntityById(id);
        if (!request.getArrivalTime().isAfter(request.getDepartureTime())) {
            throw new BadRequestException("Arrival time must be after departure time");
        }
        Bus bus = busService.findEntityById(request.getBusId());
        Route route = routeService.findEntityById(request.getRouteId());

        schedule.setBusId(bus.getId());
        schedule.setRouteId(route.getId());
        schedule.setBusNumber(bus.getBusNumber());
        schedule.setOperatorName(bus.getOperatorName());
        schedule.setBusType(bus.getBusType());
        schedule.setSource(route.getSource());
        schedule.setDestination(route.getDestination());
        schedule.setSourceNormalized(route.getSourceNormalized());
        schedule.setDestinationNormalized(route.getDestinationNormalized());
        schedule.setDepartureTime(request.getDepartureTime());
        schedule.setArrivalTime(request.getArrivalTime());
        schedule.setTravelDate(request.getDepartureTime().toLocalDate());
        schedule.setBaseFare(request.getBaseFare());
        schedule.setAmenities(bus.getAmenities());
        schedule.setStops(route.getStops());

        return mapToDTO(scheduleRepository.save(schedule));
    }

    public void deleteSchedule(String id) {
        Schedule schedule = findEntityById(id);
        schedule.setStatus("CANCELLED");
        scheduleRepository.save(schedule);
    }

    public SeatMapResponseDTO getSeatMap(String scheduleId, String currentUserId) {
        Schedule schedule = findEntityById(scheduleId);
        LocalDateTime now = LocalDateTime.now();

        List<SeatLock> locks = seatLockRepository.findByScheduleId(scheduleId);
        List<Integer> confirmedSeats = new ArrayList<>();
        List<Integer> heldSeats = new ArrayList<>();
        List<Integer> myHeldSeats = new ArrayList<>();

        for (SeatLock lock : locks) {
            if ("CONFIRMED".equals(lock.getStatus())) {
                confirmedSeats.add(lock.getSeatNumber());
            } else if ("HELD".equals(lock.getStatus())) {
                if (lock.getExpiresAt() != null && lock.getExpiresAt().isAfter(now)) {
                    if (currentUserId != null && currentUserId.equals(lock.getUserId())) {
                        myHeldSeats.add(lock.getSeatNumber());
                    } else {
                        heldSeats.add(lock.getSeatNumber());
                    }
                } else {
                    // Clean up expired hold lazily
                    seatLockRepository.delete(lock);
                }
            }
        }

        int computedAvailable = Math.max(0, schedule.getTotalSeats() - confirmedSeats.size() - heldSeats.size() - myHeldSeats.size());

        return SeatMapResponseDTO.builder()
                .scheduleId(schedule.getId())
                .busNumber(schedule.getBusNumber())
                .busType(schedule.getBusType())
                .totalSeats(schedule.getTotalSeats())
                .availableSeats(computedAvailable)
                .baseFare(schedule.getBaseFare())
                .taxRate(taxRate)
                .holdMinutes(holdMinutes)
                .confirmedSeats(confirmedSeats)
                .heldSeats(heldSeats)
                .myHeldSeats(myHeldSeats)
                .build();
    }

    public Schedule findEntityById(String id) {
        return scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found with ID: " + id));
    }

    public ScheduleResponseDTO mapToDTO(Schedule s) {
        return ScheduleResponseDTO.builder()
                .id(s.getId())
                .busId(s.getBusId())
                .routeId(s.getRouteId())
                .busNumber(s.getBusNumber())
                .operatorName(s.getOperatorName())
                .busType(s.getBusType())
                .source(s.getSource())
                .destination(s.getDestination())
                .departureTime(s.getDepartureTime())
                .arrivalTime(s.getArrivalTime())
                .travelDate(s.getTravelDate())
                .baseFare(s.getBaseFare())
                .totalSeats(s.getTotalSeats())
                .availableSeats(s.getAvailableSeats())
                .amenities(s.getAmenities())
                .stops(s.getStops())
                .sourceLat(s.getSourceLat())
                .sourceLng(s.getSourceLng())
                .destLat(s.getDestLat())
                .destLng(s.getDestLng())
                .status(s.getStatus())
                .build();
    }
}
