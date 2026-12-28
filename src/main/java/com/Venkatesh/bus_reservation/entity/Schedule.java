package com.Venkatesh.bus_reservation.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Document(collection = "schedules")
@CompoundIndexes({
        @CompoundIndex(name = "idx_sched_search", def = "{'sourceNormalized': 1, 'destinationNormalized': 1, 'travelDate': 1, 'status': 1}"),
        @CompoundIndex(name = "uniq_bus_departure", def = "{'busId': 1, 'departureTime': 1}", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Schedule {

    @Id
    private String id;

    @Indexed
    private String busId;

    @Indexed
    private String routeId;

    private String busNumber;

    private String operatorName;

    private String busType;

    private String source;

    private String destination;

    @Indexed
    private String sourceNormalized;

    @Indexed
    private String destinationNormalized;

    @Indexed
    private LocalDateTime departureTime;

    private LocalDateTime arrivalTime;

    @Indexed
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

    @Builder.Default
    private String status = "SCHEDULED"; // SCHEDULED, CANCELLED, COMPLETED

    private LocalDateTime createdAt;
}
