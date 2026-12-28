package com.Venkatesh.bus_reservation.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RouteResponseDTO {
    private String id;
    private String source;
    private String destination;
    private Integer distanceKm;
    private Integer estimatedDurationMinutes;
    private List<String> stops;
    private Double sourceLat;
    private Double sourceLng;
    private Double destLat;
    private Double destLng;
    private boolean active;
    private LocalDateTime createdAt;
}
