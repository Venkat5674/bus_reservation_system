package com.Venkatesh.bus_reservation.controller;

import com.Venkatesh.bus_reservation.MongoTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ViewRenderIntegrationTest extends MongoTestSupport {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void allUiViews_RenderCleanly() throws Exception {
        String[] paths = {
                "/", "/login", "/login-selection", "/register", "/admin-login",
                "/bus-search", "/seat-selection", "/passenger-details", "/payment",
                "/confirmation", "/my-bookings", "/user-dashboard", "/profile",
                "/admin-dashboard", "/admin/buses", "/admin/routes", "/admin/schedules"
        };
        for (String path : paths) {
            mockMvc.perform(get(path))
                    .andExpect(status().isOk());
        }
    }
}
