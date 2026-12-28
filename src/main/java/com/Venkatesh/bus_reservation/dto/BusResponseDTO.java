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
public class BusResponseDTO {
    private String id;
    private String busNumber;
    private String operatorName;
    private String busType;
    private Integer totalSeats;
    private List<String> amenities;
    private boolean active;
    private LocalDateTime createdAt;
}
