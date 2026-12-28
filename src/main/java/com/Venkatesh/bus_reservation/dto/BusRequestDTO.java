package com.Venkatesh.bus_reservation.dto;

import jakarta.validation.constraints.Max;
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
public class BusRequestDTO {

    @NotBlank(message = "Bus number is required")
    private String busNumber;

    @NotBlank(message = "Operator name is required")
    private String operatorName;

    @NotBlank(message = "Bus type is required")
    private String busType;

    @NotNull(message = "Total seats is required")
    @Min(value = 12, message = "Total seats must be at least 12")
    @Max(value = 60, message = "Total seats cannot exceed 60")
    private Integer totalSeats;

    private List<String> amenities;
}
