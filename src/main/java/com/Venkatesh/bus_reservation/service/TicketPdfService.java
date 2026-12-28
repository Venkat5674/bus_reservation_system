package com.Venkatesh.bus_reservation.service;

import com.Venkatesh.bus_reservation.entity.Booking;
import com.Venkatesh.bus_reservation.entity.PassengerInfo;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

@Service
public class TicketPdfService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    public byte[] generateTicketPdf(Booking booking) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 20, Font.BOLD, new Color(216, 78, 85));
            Font subtitleFont = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(100, 116, 139));
            Font sectionFont = new Font(Font.HELVETICA, 12, Font.BOLD, new Color(15, 23, 42));
            Font labelFont = new Font(Font.HELVETICA, 9, Font.BOLD, new Color(71, 85, 105));
            Font valueFont = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(15, 23, 42));
            Font badgeFont = new Font(Font.HELVETICA, 11, Font.BOLD, Color.WHITE);

            // Header Banner
            PdfPTable header = new PdfPTable(2);
            header.setWidthPercentage(100);
            header.setWidths(new float[]{3f, 1.5f});

            PdfPCell brandCell = new PdfPCell();
            brandCell.setBorder(Rectangle.NO_BORDER);
            brandCell.addElement(new Paragraph("BUSBOOKER E-TICKET", titleFont));
            brandCell.addElement(new Paragraph("Official Electronic Boarding Pass", subtitleFont));
            header.addCell(brandCell);

            PdfPCell statusCell = new PdfPCell();
            statusCell.setBackgroundColor("CONFIRMED".equals(booking.getStatus())
                    ? new Color(16, 185, 129) : new Color(239, 68, 68));
            statusCell.setPadding(10);
            statusCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            statusCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            Paragraph pStatus = new Paragraph(booking.getStatus() + "\nPNR: " + booking.getPnr(), badgeFont);
            pStatus.setAlignment(Element.ALIGN_CENTER);
            statusCell.addElement(pStatus);
            header.addCell(statusCell);

            document.add(header);
            document.add(new Paragraph(" "));

            // Journey Summary Table
            Paragraph tripHeader = new Paragraph("Journey Details", sectionFont);
            document.add(tripHeader);
            document.add(new Paragraph(" "));

            PdfPTable tripTable = new PdfPTable(2);
            tripTable.setWidthPercentage(100);
            addKvRow(tripTable, "Route", booking.getSource() + "  ->  " + booking.getDestination(), labelFont, valueFont);
            addKvRow(tripTable, "Operator & Bus", booking.getOperatorName() + " (" + booking.getBusNumber() + ")", labelFont, valueFont);
            addKvRow(tripTable, "Coach Type", booking.getBusType() != null ? booking.getBusType() : "AC Express", labelFont, valueFont);
            addKvRow(tripTable, "Departure", booking.getDepartureTime() != null ? booking.getDepartureTime().format(DATE_FMT) : "-", labelFont, valueFont);
            addKvRow(tripTable, "Arrival", booking.getArrivalTime() != null ? booking.getArrivalTime().format(DATE_FMT) : "-", labelFont, valueFont);
            addKvRow(tripTable, "Seats Reserved", String.valueOf(booking.getSeatNumbers()), labelFont, valueFont);
            addKvRow(tripTable, "Contact Email", booking.getContactEmail() != null ? booking.getContactEmail() : "-", labelFont, valueFont);
            document.add(tripTable);
            document.add(new Paragraph(" "));

            // Passenger Manifest
            document.add(new Paragraph("Passenger Manifest", sectionFont));
            document.add(new Paragraph(" "));

            PdfPTable paxTable = new PdfPTable(4);
            paxTable.setWidthPercentage(100);
            paxTable.setWidths(new float[]{1f, 3f, 1f, 1.5f});
            addTableHeader(paxTable, new String[]{"Seat #", "Passenger Name", "Age", "Gender"});

            if (booking.getPassengers() != null && !booking.getPassengers().isEmpty()) {
                for (PassengerInfo p : booking.getPassengers()) {
                    addCell(paxTable, String.valueOf(p.getSeatNumber()), valueFont);
                    addCell(paxTable, p.getName(), valueFont);
                    addCell(paxTable, p.getAge() != null ? String.valueOf(p.getAge()) : "-", valueFont);
                    addCell(paxTable, p.getGender() != null ? p.getGender() : "-", valueFont);
                }
            } else if (booking.getSeatNumbers() != null) {
                for (Integer seat : booking.getSeatNumbers()) {
                    addCell(paxTable, String.valueOf(seat), valueFont);
                    addCell(paxTable, booking.getContactName() != null ? booking.getContactName() : "Passenger", valueFont);
                    addCell(paxTable, "-", valueFont);
                    addCell(paxTable, "-", valueFont);
                }
            }
            document.add(paxTable);
            document.add(new Paragraph(" "));

            // Fare Breakdown
            document.add(new Paragraph("Fare & Payment Summary", sectionFont));
            document.add(new Paragraph(" "));

            PdfPTable fareTable = new PdfPTable(2);
            fareTable.setWidthPercentage(100);
            addKvRow(fareTable, "Base Fare", String.format("$%.2f", booking.getBaseFare() != null ? booking.getBaseFare() : 0.0), labelFont, valueFont);
            addKvRow(fareTable, "Taxes & Service Fee (5%)", String.format("$%.2f", booking.getTaxAmount() != null ? booking.getTaxAmount() : 0.0), labelFont, valueFont);
            addKvRow(fareTable, "Total Paid", String.format("$%.2f", booking.getTotalAmount() != null ? booking.getTotalAmount() : 0.0), labelFont, valueFont);
            addKvRow(fareTable, "Payment Status", booking.getPaymentStatus() != null ? booking.getPaymentStatus() : "-", labelFont, valueFont);
            document.add(fareTable);
            document.add(new Paragraph(" "));

            Paragraph footer = new Paragraph(
                    "Important: Please carry a valid government photo ID and arrive at the boarding point 15 minutes before departure. "
                            + "Generated electronically by BusBooker Cloud Reservation System.",
                    subtitleFont);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate e-ticket PDF: " + ex.getMessage(), ex);
        }
    }

    private void addKvRow(PdfPTable table, String key, String val, Font keyFont, Font valFont) {
        PdfPCell c1 = new PdfPCell(new Phrase(key, keyFont));
        c1.setBackgroundColor(new Color(248, 250, 252));
        c1.setPadding(7);
        PdfPCell c2 = new PdfPCell(new Phrase(val != null ? val : "-", valFont));
        c2.setPadding(7);
        table.addCell(c1);
        table.addCell(c2);
    }

    private void addTableHeader(PdfPTable table, String[] headers) {
        Font hdrFont = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, hdrFont));
            cell.setBackgroundColor(new Color(30, 41, 59));
            cell.setPadding(7);
            table.addCell(cell);
        }
    }

    private void addCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "-", font));
        cell.setPadding(7);
        table.addCell(cell);
    }
}
