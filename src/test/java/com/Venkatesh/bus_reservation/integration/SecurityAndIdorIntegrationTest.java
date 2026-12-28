package com.Venkatesh.bus_reservation.integration;

import com.Venkatesh.bus_reservation.MongoTestSupport;
import com.Venkatesh.bus_reservation.dto.*;
import com.Venkatesh.bus_reservation.repository.*;
import com.Venkatesh.bus_reservation.service.BusService;
import com.Venkatesh.bus_reservation.service.RouteService;
import com.Venkatesh.bus_reservation.service.ScheduleService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityAndIdorIntegrationTest extends MongoTestSupport {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private BusRepository busRepository;
    @Autowired private RouteRepository routeRepository;
    @Autowired private ScheduleRepository scheduleRepository;
    @Autowired private SeatLockRepository seatLockRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private BusService busService;
    @Autowired private RouteService routeService;
    @Autowired private ScheduleService scheduleService;

    private String scheduleId;

    @BeforeEach
    void setup() {
        seatLockRepository.deleteAll();
        bookingRepository.deleteAll();
        scheduleRepository.deleteAll();
        routeRepository.deleteAll();
        busRepository.deleteAll();
        userRepository.deleteAll();

        BusResponseDTO bus = busService.createBus(BusRequestDTO.builder()
                .busNumber("SEC-BUS-01")
                .operatorName("Secure Line")
                .busType("AC_SEATER")
                .totalSeats(40)
                .build());

        RouteResponseDTO route = routeService.createRoute(RouteRequestDTO.builder()
                .source("Mumbai")
                .destination("Pune")
                .distanceKm(150)
                .estimatedDurationMinutes(180)
                .build());

        ScheduleResponseDTO sched = scheduleService.createSchedule(ScheduleRequestDTO.builder()
                .busId(bus.getId())
                .routeId(route.getId())
                .departureTime(LocalDateTime.now().plusDays(1))
                .arrivalTime(LocalDateTime.now().plusDays(1).plusHours(3))
                .baseFare(15.0)
                .build());
        this.scheduleId = sched.getId();
    }

    @Test
    void idorAndRbacEnforcement_WorksEndToEnd() throws Exception {
        // 1. Register Passenger A & Passenger B
        String tokenA = registerAndGetToken("Alice", "alice@sec.com", "Password@1");
        String tokenB = registerAndGetToken("Bob", "bob@sec.com", "Password@1");

        // 2. Unauthenticated hold fails with 401
        mockMvc.perform(post("/api/holds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(SeatHoldRequestDTO.builder()
                                .scheduleId(scheduleId)
                                .seatNumbers(List.of(3))
                                .build())))
                .andExpect(status().isUnauthorized());

        // 3. Invalid JWT token does NOT crash with 500 on public search
        mockMvc.perform(get("/api/schedules/search")
                        .header("Authorization", "Bearer malformed.jwt.token"))
                .andExpect(status().isOk());

        // 4. Passenger A holds seat 3
        MvcResult holdResult = mockMvc.perform(post("/api/holds")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(SeatHoldRequestDTO.builder()
                                .scheduleId(scheduleId)
                                .seatNumbers(List.of(3))
                                .build())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("HELD"))
                .andReturn();

        JsonNode holdJson = objectMapper.readTree(holdResult.getResponse().getContentAsString());
        String bookingIdA = holdJson.get("data").get("id").asText();

        // 5. Passenger B CANNOT view, cancel, or download PDF of Passenger A's booking (IDOR blocked -> 403)
        mockMvc.perform(get("/api/bookings/" + bookingIdA)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/bookings/cancel/" + bookingIdA)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/tickets/" + bookingIdA + "/pdf")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isForbidden());

        // 6. Passenger CANNOT access Admin-only endpoints (GET /api/bookings, /api/admin/reports/summary, /api/users)
        mockMvc.perform(get("/api/bookings")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/reports/summary")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden());

        // 7. Passenger A can view their own booking
        mockMvc.perform(get("/api/bookings/" + bookingIdA)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(bookingIdA));
    }

    private String registerAndGetToken(String name, String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RegisterRequest.builder()
                                .name(name)
                                .email(email)
                                .password(password)
                                .build())))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals("ROLE_PASSENGER", root.get("data").get("role").asText());
        return root.get("data").get("token").asText();
    }
}
