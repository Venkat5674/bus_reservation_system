package com.Venkatesh.bus_reservation.entity;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PassengerInfo {
    private Integer seatNumber;
    private String name;
    private Integer age;
    private String gender; // MALE, FEMALE, OTHER
}
