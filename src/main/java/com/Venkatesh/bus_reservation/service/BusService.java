package com.Venkatesh.bus_reservation.service;

import com.Venkatesh.bus_reservation.dto.BusRequestDTO;
import com.Venkatesh.bus_reservation.dto.BusResponseDTO;
import com.Venkatesh.bus_reservation.entity.Bus;
import com.Venkatesh.bus_reservation.exception.ConflictException;
import com.Venkatesh.bus_reservation.exception.ResourceNotFoundException;
import com.Venkatesh.bus_reservation.repository.BusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BusService {

    private final BusRepository busRepository;

    public BusResponseDTO createBus(BusRequestDTO request) {
        String cleanNumber = request.getBusNumber().trim().toUpperCase();
        if (busRepository.existsByBusNumber(cleanNumber)) {
            throw new ConflictException("Bus number " + cleanNumber + " already exists");
        }

        Bus bus = Bus.builder()
                .busNumber(cleanNumber)
                .operatorName(request.getOperatorName().trim())
                .busType(request.getBusType().trim().toUpperCase())
                .totalSeats(request.getTotalSeats())
                .amenities(request.getAmenities() != null && !request.getAmenities().isEmpty()
                        ? request.getAmenities()
                        : List.of("AC", "Wi-Fi", "USB Charging", "GPS Tracking"))
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();

        return mapToDTO(busRepository.save(bus));
    }

    public Page<BusResponseDTO> getAllBuses(Pageable pageable) {
        return busRepository.findAll(pageable).map(this::mapToDTO);
    }

    public BusResponseDTO getBusById(String id) {
        return mapToDTO(findEntityById(id));
    }

    public BusResponseDTO updateBus(String id, BusRequestDTO request) {
        Bus bus = findEntityById(id);
        String cleanNumber = request.getBusNumber().trim().toUpperCase();
        if (!bus.getBusNumber().equals(cleanNumber) && busRepository.existsByBusNumber(cleanNumber)) {
            throw new ConflictException("Bus number " + cleanNumber + " already exists");
        }
        bus.setBusNumber(cleanNumber);
        bus.setOperatorName(request.getOperatorName().trim());
        bus.setBusType(request.getBusType().trim().toUpperCase());
        bus.setTotalSeats(request.getTotalSeats());
        if (request.getAmenities() != null) {
            bus.setAmenities(request.getAmenities());
        }
        return mapToDTO(busRepository.save(bus));
    }

    public void deleteBus(String id) {
        Bus bus = findEntityById(id);
        busRepository.delete(bus);
    }

    public Bus findEntityById(String id) {
        return busRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found with ID: " + id));
    }

    public BusResponseDTO mapToDTO(Bus bus) {
        return BusResponseDTO.builder()
                .id(bus.getId())
                .busNumber(bus.getBusNumber())
                .operatorName(bus.getOperatorName())
                .busType(bus.getBusType())
                .totalSeats(bus.getTotalSeats())
                .amenities(bus.getAmenities())
                .active(bus.isActive())
                .createdAt(bus.getCreatedAt())
                .build();
    }
}
