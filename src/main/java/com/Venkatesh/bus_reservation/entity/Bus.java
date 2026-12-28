package com.Venkatesh.bus_reservation.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Document(collection = "buses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bus {

    @Id
    private String id;

    @Indexed(unique = true)
    private String busNumber;

    private String operatorName;

    private String busType; // AC_SLEEPER, AC_SEATER, NON_AC_SLEEPER, VOLVO_MULTI_AXLE

    private Integer totalSeats;

    private List<String> amenities;

    @Builder.Default
    private boolean active = true;

    private LocalDateTime createdAt;
}
