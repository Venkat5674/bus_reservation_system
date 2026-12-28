package com.Venkatesh.bus_reservation.repository;

import com.Venkatesh.bus_reservation.entity.Bus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface BusRepository extends MongoRepository<Bus, String> {

    boolean existsByBusNumber(String busNumber);

    Optional<Bus> findByBusNumber(String busNumber);

    List<Bus> findByActiveTrue();
}
