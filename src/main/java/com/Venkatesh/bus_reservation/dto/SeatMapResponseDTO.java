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
public class SeatMapResponseDTO {
    private String scheduleId;
    private String busNumber;
    private String busType;
    private Integer totalSeats;
    private Integer availableSeats;
    private Double baseFare;
    private Double taxRate;
    private Integer holdMinutes;
    private List<Integer> confirmedSeats;
    private List<Integer> heldSeats;
    private List<Integer> myHeldSeats;
}
