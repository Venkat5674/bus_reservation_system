package com.Venkatesh.bus_reservation.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ScheduleResponseDTO {
    private String id;
    private String busId;
    private String routeId;
    private String busNumber;
    private String operatorName;
    private String busType;
    private String source;
    private String destination;
    private LocalDateTime departureTime;
    private LocalDateTime arrivalTime;
    private LocalDate travelDate;
    private Double baseFare;
    private Integer totalSeats;
    private Integer availableSeats;
    private List<String> amenities;
    private List<String> stops;
    private Double sourceLat;
    private Double sourceLng;
    private Double destLat;
    private Double destLng;
    private String status;
}
