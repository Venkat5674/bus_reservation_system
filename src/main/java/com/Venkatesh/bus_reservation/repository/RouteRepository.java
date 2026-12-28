package com.Venkatesh.bus_reservation.repository;

import com.Venkatesh.bus_reservation.entity.Route;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface RouteRepository extends MongoRepository<Route, String> {

    Optional<Route> findBySourceNormalizedAndDestinationNormalized(String sourceNormalized, String destinationNormalized);

    boolean existsBySourceNormalizedAndDestinationNormalized(String sourceNormalized, String destinationNormalized);

    List<Route> findByActiveTrue();
}
