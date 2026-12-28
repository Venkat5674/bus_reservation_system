package com.Venkatesh.bus_reservation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PassengerDetailsRequestDTO {

    @NotBlank(message = "Contact name is required")
    private String contactName;

    @NotBlank(message = "Contact email is required")
    @Email(message = "Valid contact email is required")
    private String contactEmail;

    @NotBlank(message = "Contact phone is required")
    @Pattern(regexp = "^[+0-9\\s-]{7,20}$", message = "Valid contact phone number is required")
    private String contactPhone;

    @NotEmpty(message = "Passenger details are required")
    @Valid
    private List<PassengerItemDTO> passengers;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class PassengerItemDTO {
        @NotNull(message = "Seat number is required")
        private Integer seatNumber;

        @NotBlank(message = "Passenger name is required")
        private String name;

        @NotNull(message = "Passenger age is required")
        @Min(value = 1, message = "Age must be at least 1")
        @Max(value = 120, message = "Age must be realistic")
        private Integer age;

        @NotBlank(message = "Gender is required")
        private String gender;
    }
}
