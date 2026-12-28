package com.Venkatesh.bus_reservation.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Document(collection = "routes")
@CompoundIndex(name = "uniq_route_src_dest", def = "{'sourceNormalized': 1, 'destinationNormalized': 1}", unique = true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Route {

    @Id
    private String id;

    private String source;

    private String destination;

    @Indexed
    private String sourceNormalized;

    @Indexed
    private String destinationNormalized;

    private Integer distanceKm;

    private Integer estimatedDurationMinutes;

    private List<String> stops;

    private Double sourceLat;

    private Double sourceLng;

    private Double destLat;

    private Double destLng;

    @Builder.Default
    private boolean active = true;

    private LocalDateTime createdAt;
}
