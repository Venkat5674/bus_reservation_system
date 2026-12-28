package com.Venkatesh.bus_reservation.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RouteRequestDTO {

    @NotBlank(message = "Source city is required")
    private String source;

    @NotBlank(message = "Destination city is required")
    private String destination;

    @NotNull(message = "Distance in km is required")
    @Min(value = 10, message = "Distance must be at least 10 km")
    private Integer distanceKm;

    @NotNull(message = "Estimated duration in minutes is required")
    @Min(value = 15, message = "Duration must be at least 15 minutes")
    private Integer estimatedDurationMinutes;

    private List<String> stops;

    private Double sourceLat;
    private Double sourceLng;
    private Double destLat;
    private Double destLng;
}
