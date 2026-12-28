package com.Venkatesh.bus_reservation.controller;

import com.Venkatesh.bus_reservation.MongoTestSupport;
import com.Venkatesh.bus_reservation.dto.BusRequestDTO;
import com.Venkatesh.bus_reservation.dto.BusResponseDTO;
import com.Venkatesh.bus_reservation.dto.ScheduleResponseDTO;
import com.Venkatesh.bus_reservation.service.BusService;
import com.Venkatesh.bus_reservation.service.ScheduleService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BusControllerTest extends MongoTestSupport {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private BusService busService;

    @MockitoBean
    private ScheduleService scheduleService;

    @Test
    void getAllBuses_PublicAccess_ReturnsOk() throws Exception {
        BusResponseDTO bus = BusResponseDTO.builder()
                .id("bus-1")
                .busNumber("BUS-001")
                .operatorName("Royal Travels")
                .busType("AC_SLEEPER")
                .totalSeats(40)
                .active(true)
                .build();

        when(busService.getAllBuses(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(bus)));

        mockMvc.perform(get("/api/buses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].busNumber").value("BUS-001"));
    }

    @Test
    void searchSchedules_PublicAccess_ReturnsOk() throws Exception {
        ScheduleResponseDTO sched = ScheduleResponseDTO.builder()
                .id("sched-1")
                .busNumber("BUS-002")
                .source("CityA")
                .destination("CityB")
                .totalSeats(40)
                .availableSeats(38)
                .baseFare(30.0)
                .departureTime(LocalDateTime.now().plusDays(1))
                .arrivalTime(LocalDateTime.now().plusDays(1).plusHours(3))
                .status("SCHEDULED")
                .build();

        when(scheduleService.searchSchedules(any(), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(sched)));

        mockMvc.perform(get("/api/schedules/search")
                        .param("source", "CityA")
                        .param("destination", "CityB"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].busNumber").value("BUS-002"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createBus_AdminRole_ReturnsOk() throws Exception {
        BusRequestDTO request = BusRequestDTO.builder()
                .busNumber("BUS-NEW-100")
                .operatorName("BusBooker Express")
                .busType("AC_SEATER")
                .totalSeats(40)
                .build();

        BusResponseDTO saved = BusResponseDTO.builder()
                .id("bus-new")
                .busNumber("BUS-NEW-100")
                .operatorName("BusBooker Express")
                .busType("AC_SEATER")
                .totalSeats(40)
                .build();

        when(busService.createBus(any(BusRequestDTO.class))).thenReturn(saved);

        mockMvc.perform(post("/api/buses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.busNumber").value("BUS-NEW-100"));
    }

    @Test
    @WithMockUser(roles = "PASSENGER")
    void createBus_PassengerRole_ReturnsForbidden() throws Exception {
        BusRequestDTO request = BusRequestDTO.builder()
                .busNumber("BUS-NEW-101")
                .operatorName("Hacker Bus")
                .busType("AC_SEATER")
                .totalSeats(40)
                .build();

        mockMvc.perform(post("/api/buses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }
}
