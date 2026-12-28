package com.Venkatesh.bus_reservation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SeatHoldRequestDTO {

    @NotBlank(message = "Schedule ID is required")
    private String scheduleId;

    @NotEmpty(message = "Select at least one seat")
    @Size(max = 6, message = "Maximum 6 seats can be booked at once")
    private List<Integer> seatNumbers;
}
