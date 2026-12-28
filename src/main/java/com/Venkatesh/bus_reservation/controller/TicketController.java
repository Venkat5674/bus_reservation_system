package com.Venkatesh.bus_reservation.controller;

import com.Venkatesh.bus_reservation.entity.Booking;
import com.Venkatesh.bus_reservation.service.BookingService;
import com.Venkatesh.bus_reservation.service.TicketPdfService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final BookingService bookingService;
    private final TicketPdfService ticketPdfService;

    @GetMapping("/{bookingId}/pdf")
    public ResponseEntity<byte[]> downloadTicketPdf(
            Authentication authentication,
            @PathVariable String bookingId) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        Booking booking = bookingService.findBookingEntityForUser(authentication.getName(), isAdmin, bookingId);
        byte[] pdfBytes = ticketPdfService.generateTicketPdf(booking);

        String filename = "BusBooker-Ticket-" + booking.getPnr() + ".pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdfBytes.length)
                .body(pdfBytes);
    }
}
