package com.Venkatesh.bus_reservation.service;

import com.Venkatesh.bus_reservation.entity.Booking;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class HttpsEmailService {

    private final ObjectMapper objectMapper;

    @Value("${app.email.provider:log}")
    private String provider;

    @Value("${app.email.api-key:}")
    private String apiKey;

    @Value("${app.email.from:BusBooker <no-reply@busbooker.app>}")
    private String fromAddress;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Async
    public void sendBookingConfirmation(Booking booking) {
        if (booking == null || booking.getContactEmail() == null || booking.getContactEmail().isBlank()) {
            return;
        }
        String subject = "BusBooker E-Ticket Confirmed | PNR " + booking.getPnr();
        String html = buildConfirmationHtml(booking);
        dispatchEmail(booking.getContactEmail(), booking.getContactName(), subject, html);
    }

    @Async
    public void sendCancellationEmail(Booking booking) {
        if (booking == null || booking.getContactEmail() == null || booking.getContactEmail().isBlank()) {
            return;
        }
        String subject = "BusBooker Ticket Cancelled & Refund Processed | PNR " + booking.getPnr();
        String html = "<div style='font-family:sans-serif;max-width:600px;margin:auto;padding:24px;border:1px solid #e2e8f0;border-radius:12px;'>"
                + "<h2 style='color:#d84e55;margin-top:0;'>Ticket Cancelled</h2>"
                + "<p>Hello " + escapeHtml(booking.getContactName()) + ",</p>"
                + "<p>Your reservation <strong>" + escapeHtml(booking.getPnr()) + "</strong> ("
                + escapeHtml(booking.getSource()) + " &rarr; " + escapeHtml(booking.getDestination()) + ") has been cancelled.</p>"
                + "<p><strong>Refund Amount:</strong> $" + String.format("%.2f", booking.getRefundAmount() != null ? booking.getRefundAmount() : 0.0) + "</p>"
                + "<p style='color:#64748b;font-size:12px;'>BusBooker Automated Notification</p></div>";
        dispatchEmail(booking.getContactEmail(), booking.getContactName(), subject, html);
    }

    private void dispatchEmail(String toEmail, String toName, String subject, String htmlContent) {
        if (apiKey == null || apiKey.isBlank() || "log".equalsIgnoreCase(provider)) {
            log.info("[EMAIL-HTTPS-DRYRUN] To: {} | Subject: {}", toEmail, subject);
            return;
        }

        try {
            HttpRequest request;
            if ("brevo".equalsIgnoreCase(provider)) {
                Map<String, Object> payload = Map.of(
                        "sender", Map.of("name", "BusBooker", "email", extractEmail(fromAddress)),
                        "to", List.of(Map.of("email", toEmail, "name", toName != null ? toName : toEmail)),
                        "subject", subject,
                        "htmlContent", htmlContent
                );
                request = HttpRequest.newBuilder()
                        .uri(URI.create("https://api.brevo.com/v3/smtp/email"))
                        .timeout(Duration.ofSeconds(12))
                        .header("Content-Type", "application/json")
                        .header("api-key", apiKey)
                        .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                        .build();
            } else {
                // Default HTTPS API: Resend (https://api.resend.com/emails)
                Map<String, Object> payload = Map.of(
                        "from", fromAddress,
                        "to", List.of(toEmail),
                        "subject", subject,
                        "html", htmlContent
                );
                request = HttpRequest.newBuilder()
                        .uri(URI.create("https://api.resend.com/emails"))
                        .timeout(Duration.ofSeconds(12))
                        .header("Content-Type", "application/json")
                        .header("Authorization", "Bearer " + apiKey)
                        .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                        .build();
            }

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("HTTPS email sent via {} to {} (status={})", provider, toEmail, response.statusCode());
            } else {
                log.warn("HTTPS email API {} returned status {}: {}", provider, response.statusCode(), response.body());
            }
        } catch (Exception ex) {
            log.warn("Failed to dispatch HTTPS email to {}: {}", toEmail, ex.getMessage());
        }
    }

    private String buildConfirmationHtml(Booking booking) {
        return "<div style='font-family:sans-serif;max-width:600px;margin:auto;padding:24px;border:1px solid #e2e8f0;border-radius:12px;'>"
                + "<h2 style='color:#d84e55;margin-top:0;'>Booking Confirmed!</h2>"
                + "<p>Hello " + escapeHtml(booking.getContactName()) + ", your seat(s) are confirmed.</p>"
                + "<div style='background:#f8fafc;padding:16px;border-radius:8px;margin:16px 0;'>"
                + "<p><strong>PNR:</strong> " + escapeHtml(booking.getPnr()) + "</p>"
                + "<p><strong>Route:</strong> " + escapeHtml(booking.getSource()) + " &rarr; " + escapeHtml(booking.getDestination()) + "</p>"
                + "<p><strong>Bus:</strong> " + escapeHtml(booking.getBusNumber()) + " (" + escapeHtml(booking.getOperatorName()) + ")</p>"
                + "<p><strong>Seats:</strong> " + escapeHtml(String.valueOf(booking.getSeatNumbers())) + "</p>"
                + "<p><strong>Total Paid:</strong> $" + String.format("%.2f", booking.getTotalAmount() != null ? booking.getTotalAmount() : 0.0) + "</p>"
                + "</div>"
                + "<p style='color:#64748b;font-size:12px;'>Arrive 15 minutes before departure. Download your PDF ticket from My Bookings.</p></div>";
    }

    private String extractEmail(String raw) {
        if (raw != null && raw.contains("<") && raw.contains(">")) {
            return raw.substring(raw.indexOf('<') + 1, raw.indexOf('>')).trim();
        }
        return raw != null ? raw.trim() : "no-reply@busbooker.app";
    }

    private String escapeHtml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
