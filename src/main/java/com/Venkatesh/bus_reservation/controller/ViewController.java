package com.Venkatesh.bus_reservation.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ViewController {

    @GetMapping("/")
    public String home() {
        return "home";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/login-selection")
    public String loginSelection() {
        return "login-selection";
    }

    @GetMapping("/admin-login")
    public String adminLogin() {
        return "admin-login";
    }

    @GetMapping("/register")
    public String register() {
        return "register";
    }

    @GetMapping({"/bus-search", "/search"})
    public String busSearch() {
        return "bus-search";
    }

    @GetMapping("/seat-selection")
    public String seatSelection() {
        return "seat-selection";
    }

    @GetMapping("/passenger-details")
    public String passengerDetails() {
        return "passenger-details";
    }

    @GetMapping("/payment")
    public String payment() {
        return "payment";
    }

    @GetMapping("/confirmation")
    public String confirmation() {
        return "confirmation";
    }

    @GetMapping({"/my-bookings", "/user-dashboard"})
    public String myBookings() {
        return "user-dashboard";
    }

    @GetMapping("/profile")
    public String profile() {
        return "profile";
    }

    @GetMapping("/admin-dashboard")
    public String adminDashboard() {
        return "admin-dashboard";
    }

    @GetMapping("/admin/buses")
    public String adminBuses() {
        return "admin/buses";
    }

    @GetMapping("/admin/routes")
    public String adminRoutes() {
        return "admin/routes";
    }

    @GetMapping("/admin/schedules")
    public String adminSchedules() {
        return "admin/schedules";
    }
}
