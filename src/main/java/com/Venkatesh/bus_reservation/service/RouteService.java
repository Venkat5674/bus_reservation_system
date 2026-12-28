package com.Venkatesh.bus_reservation.service;

import com.Venkatesh.bus_reservation.dto.RouteRequestDTO;
import com.Venkatesh.bus_reservation.dto.RouteResponseDTO;
import com.Venkatesh.bus_reservation.entity.Route;
import com.Venkatesh.bus_reservation.exception.BadRequestException;
import com.Venkatesh.bus_reservation.exception.ConflictException;
import com.Venkatesh.bus_reservation.exception.ResourceNotFoundException;
import com.Venkatesh.bus_reservation.repository.RouteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RouteService {

    private static final Map<String, double[]> CITY_COORDINATES = Map.ofEntries(
            Map.entry("hyderabad", new double[]{17.3850, 78.4867}),
            Map.entry("bangalore", new double[]{12.9716, 77.5946}),
            Map.entry("bengaluru", new double[]{12.9716, 77.5946}),
            Map.entry("mumbai", new double[]{19.0760, 72.8777}),
            Map.entry("pune", new double[]{18.5204, 73.8567}),
            Map.entry("chennai", new double[]{13.0827, 80.2707}),
            Map.entry("delhi", new double[]{28.6139, 77.2090}),
            Map.entry("jaipur", new double[]{26.9124, 75.7873}),
            Map.entry("goa", new double[]{15.2993, 74.1240}),
            Map.entry("vijayawada", new double[]{16.5062, 80.6480}),
            Map.entry("visakhapatnam", new double[]{17.6868, 83.2185}),
            Map.entry("vizag", new double[]{17.6868, 83.2185}),
            Map.entry("tirupati", new double[]{13.6288, 79.4192}),
            Map.entry("coimbatore", new double[]{11.0168, 76.9558}),
            Map.entry("mysore", new double[]{12.2958, 76.6394}),
            Map.entry("kolkata", new double[]{22.5726, 88.3639}),
            Map.entry("ahmedabad", new double[]{23.0225, 72.5714})
    );

    private final RouteRepository routeRepository;

    public RouteResponseDTO createRoute(RouteRequestDTO request) {
        String source = request.getSource().trim();
        String destination = request.getDestination().trim();
        String srcNorm = source.toLowerCase();
        String destNorm = destination.toLowerCase();

        if (srcNorm.equals(destNorm)) {
            throw new BadRequestException("Source and destination cities cannot be the same");
        }
        if (routeRepository.existsBySourceNormalizedAndDestinationNormalized(srcNorm, destNorm)) {
            throw new ConflictException("Route from " + source + " to " + destination + " already exists");
        }

        double[] srcCoords = CITY_COORDINATES.getOrDefault(srcNorm, new double[]{17.3850, 78.4867});
        double[] destCoords = CITY_COORDINATES.getOrDefault(destNorm, new double[]{12.9716, 77.5946});

        Route route = Route.builder()
                .source(source)
                .destination(destination)
                .sourceNormalized(srcNorm)
                .destinationNormalized(destNorm)
                .distanceKm(request.getDistanceKm())
                .estimatedDurationMinutes(request.getEstimatedDurationMinutes())
                .stops(request.getStops() != null && !request.getStops().isEmpty()
                        ? request.getStops()
                        : List.of(source + " Central Hub", destination + " Main Terminal"))
                .sourceLat(request.getSourceLat() != null ? request.getSourceLat() : srcCoords[0])
                .sourceLng(request.getSourceLng() != null ? request.getSourceLng() : srcCoords[1])
                .destLat(request.getDestLat() != null ? request.getDestLat() : destCoords[0])
                .destLng(request.getDestLng() != null ? request.getDestLng() : destCoords[1])
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();

        return mapToDTO(routeRepository.save(route));
    }

    public Page<RouteResponseDTO> getAllRoutes(Pageable pageable) {
        return routeRepository.findAll(pageable).map(this::mapToDTO);
    }

    public RouteResponseDTO getRouteById(String id) {
        return mapToDTO(findEntityById(id));
    }

    public RouteResponseDTO updateRoute(String id, RouteRequestDTO request) {
        Route route = findEntityById(id);
        String source = request.getSource().trim();
        String destination = request.getDestination().trim();
        String srcNorm = source.toLowerCase();
        String destNorm = destination.toLowerCase();

        if (srcNorm.equals(destNorm)) {
            throw new BadRequestException("Source and destination cities cannot be the same");
        }

        route.setSource(source);
        route.setDestination(destination);
        route.setSourceNormalized(srcNorm);
        route.setDestinationNormalized(destNorm);
        route.setDistanceKm(request.getDistanceKm());
        route.setEstimatedDurationMinutes(request.getEstimatedDurationMinutes());
        if (request.getStops() != null) {
            route.setStops(request.getStops());
        }
        if (request.getSourceLat() != null) route.setSourceLat(request.getSourceLat());
        if (request.getSourceLng() != null) route.setSourceLng(request.getSourceLng());
        if (request.getDestLat() != null) route.setDestLat(request.getDestLat());
        if (request.getDestLng() != null) route.setDestLng(request.getDestLng());

        return mapToDTO(routeRepository.save(route));
    }

    public void deleteRoute(String id) {
        routeRepository.delete(findEntityById(id));
    }

    public Route findEntityById(String id) {
        return routeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Route not found with ID: " + id));
    }

    public RouteResponseDTO mapToDTO(Route route) {
        return RouteResponseDTO.builder()
                .id(route.getId())
                .source(route.getSource())
                .destination(route.getDestination())
                .distanceKm(route.getDistanceKm())
                .estimatedDurationMinutes(route.getEstimatedDurationMinutes())
                .stops(route.getStops())
                .sourceLat(route.getSourceLat())
                .sourceLng(route.getSourceLng())
                .destLat(route.getDestLat())
                .destLng(route.getDestLng())
                .active(route.isActive())
                .createdAt(route.getCreatedAt())
                .build();
    }
}
