package com.Venkatesh.bus_reservation.config;

import com.Venkatesh.bus_reservation.dto.BusRequestDTO;
import com.Venkatesh.bus_reservation.dto.RouteRequestDTO;
import com.Venkatesh.bus_reservation.dto.ScheduleRequestDTO;
import com.Venkatesh.bus_reservation.entity.User;
import com.Venkatesh.bus_reservation.repository.BusRepository;
import com.Venkatesh.bus_reservation.repository.RouteRepository;
import com.Venkatesh.bus_reservation.repository.ScheduleRepository;
import com.Venkatesh.bus_reservation.repository.UserRepository;
import com.Venkatesh.bus_reservation.service.BusService;
import com.Venkatesh.bus_reservation.service.RouteService;
import com.Venkatesh.bus_reservation.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class AdminSeeder {

    @Value("${app.admin.email:vpamudurti@gmail.com}")
    private String adminEmail;

    @Value("${app.admin.password:Venkatesh@123}")
    private String adminPassword;

    @Value("${app.admin.name:Admin Venkatesh}")
    private String adminName;

    @Value("${app.admin.sync-password:false}")
    private boolean syncAdminPassword;

    @Bean
    @Order(1)
    public CommandLineRunner seedDatabase(
            UserRepository userRepository,
            BusRepository busRepository,
            RouteRepository routeRepository,
            ScheduleRepository scheduleRepository,
            BusService busService,
            RouteService routeService,
            ScheduleService scheduleService,
            PasswordEncoder passwordEncoder) {
        return args -> {
            try {
                seedAdminAccount(userRepository, passwordEncoder);
                seedInitialCatalog(busRepository, routeRepository, scheduleRepository, busService, routeService, scheduleService);
            } catch (Exception ex) {
                log.error("Startup seeding skipped because MongoDB is currently unreachable: {}. Check MongoDB Atlas Network Access (allow 0.0.0.0/0).", ex.getMessage());
            }
        };
    }

    private void seedAdminAccount(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        if (adminEmail == null || adminEmail.isBlank()) {
            return;
        }
        String cleanEmail = adminEmail.trim().toLowerCase();
        Optional<User> existing = userRepository.findByEmail(cleanEmail);

        if (existing.isEmpty()) {
            User admin = User.builder()
                    .name(adminName)
                    .email(cleanEmail)
                    .phone("+91 90000 00001")
                    .password(passwordEncoder.encode(adminPassword))
                    .role("ROLE_ADMIN")
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
            userRepository.save(admin);
            log.info("Bootstrap admin user created: {}", cleanEmail);
        } else if (syncAdminPassword) {
            User user = existing.get();
            user.setPassword(passwordEncoder.encode(adminPassword));
            user.setRole("ROLE_ADMIN");
            user.setUpdatedAt(LocalDateTime.now());
            userRepository.save(user);
            log.info("Bootstrap admin password synchronized via APP_ADMIN_SYNC=true: {}", cleanEmail);
        } else {
            log.info("Admin account already exists: {}", cleanEmail);
        }
    }

    private void seedInitialCatalog(
            BusRepository busRepository,
            RouteRepository routeRepository,
            ScheduleRepository scheduleRepository,
            BusService busService,
            RouteService routeService,
            ScheduleService scheduleService) {
        if (busRepository.count() > 0 || routeRepository.count() > 0 || scheduleRepository.count() > 0) {
            return;
        }

        try {
            var bus1 = busService.createBus(BusRequestDTO.builder()
                    .busNumber("KA-01-BB-9001")
                    .operatorName("BusBooker Royal Express")
                    .busType("VOLVO_MULTI_AXLE")
                    .totalSeats(40)
                    .amenities(List.of("AC", "Sleeper Berth", "Wi-Fi", "USB-C Charging", "Live GPS", "Blanket"))
                    .build());

            var bus2 = busService.createBus(BusRequestDTO.builder()
                    .busNumber("TS-09-BB-4502")
                    .operatorName("Deccan Glide Travels")
                    .busType("AC_SLEEPER")
                    .totalSeats(36)
                    .amenities(List.of("AC", "Reading Light", "Water Bottle", "Live GPS"))
                    .build());

            var bus3 = busService.createBus(BusRequestDTO.builder()
                    .busNumber("MH-12-BB-7780")
                    .operatorName("Sahyadri Cruiser")
                    .busType("AC_SEATER")
                    .totalSeats(44)
                    .amenities(List.of("AC", "Pushback Seats", "Wi-Fi", "USB Charging"))
                    .build());

            var bus4 = busService.createBus(BusRequestDTO.builder()
                    .busNumber("DL-01-BB-3310")
                    .operatorName("Rajputana Express")
                    .busType("AC_SLEEPER")
                    .totalSeats(40)
                    .amenities(List.of("AC", "Live GPS", "Snacks", "Wi-Fi"))
                    .build());

            var rHydBlr = routeService.createRoute(RouteRequestDTO.builder()
                    .source("Hyderabad")
                    .destination("Bangalore")
                    .distanceKm(575)
                    .estimatedDurationMinutes(510)
                    .stops(List.of("MGBS Hyderabad", "Kurnool", "Anantapur", "Hebbal", "Majestic Bangalore"))
                    .build());

            var rMumPun = routeService.createRoute(RouteRequestDTO.builder()
                    .source("Mumbai")
                    .destination("Pune")
                    .distanceKm(148)
                    .estimatedDurationMinutes(195)
                    .stops(List.of("Dadar East", "Vashi", "Lonavala", "Wakad", "Swargate Pune"))
                    .build());

            var rBlrChe = routeService.createRoute(RouteRequestDTO.builder()
                    .source("Bangalore")
                    .destination("Chennai")
                    .distanceKm(346)
                    .estimatedDurationMinutes(390)
                    .stops(List.of("Madiwala", "Hosur", "Vellore", "Koyambedu Chennai"))
                    .build());

            var rDelJai = routeService.createRoute(RouteRequestDTO.builder()
                    .source("Delhi")
                    .destination("Jaipur")
                    .distanceKm(281)
                    .estimatedDurationMinutes(300)
                    .stops(List.of("Kashmere Gate", "Gurugram", "Behror", "Sindhi Camp Jaipur"))
                    .build());

            LocalDate tomorrow = LocalDate.now().plusDays(1);
            LocalDate dayAfter = LocalDate.now().plusDays(2);

            scheduleService.createSchedule(ScheduleRequestDTO.builder()
                    .busId(bus1.getId())
                    .routeId(rHydBlr.getId())
                    .departureTime(tomorrow.atTime(21, 30))
                    .arrivalTime(dayAfter.atTime(6, 0))
                    .baseFare(28.0)
                    .build());

            scheduleService.createSchedule(ScheduleRequestDTO.builder()
                    .busId(bus2.getId())
                    .routeId(rHydBlr.getId())
                    .departureTime(tomorrow.atTime(22, 45))
                    .arrivalTime(dayAfter.atTime(7, 15))
                    .baseFare(24.5)
                    .build());

            scheduleService.createSchedule(ScheduleRequestDTO.builder()
                    .busId(bus3.getId())
                    .routeId(rMumPun.getId())
                    .departureTime(tomorrow.atTime(8, 0))
                    .arrivalTime(tomorrow.atTime(11, 15))
                    .baseFare(14.0)
                    .build());

            scheduleService.createSchedule(ScheduleRequestDTO.builder()
                    .busId(bus1.getId())
                    .routeId(rBlrChe.getId())
                    .departureTime(dayAfter.atTime(14, 0))
                    .arrivalTime(dayAfter.atTime(20, 30))
                    .baseFare(21.0)
                    .build());

            scheduleService.createSchedule(ScheduleRequestDTO.builder()
                    .busId(bus4.getId())
                    .routeId(rDelJai.getId())
                    .departureTime(tomorrow.atTime(7, 30))
                    .arrivalTime(tomorrow.atTime(12, 30))
                    .baseFare(18.5)
                    .build());

            log.info("Sample fleet, routes, and schedules seeded into MongoDB.");
        } catch (Exception ex) {
            log.warn("Skipped optional initial catalog seed: {}", ex.getMessage());
        }
    }
}
