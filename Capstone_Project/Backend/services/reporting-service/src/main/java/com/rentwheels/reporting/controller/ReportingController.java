package com.rentwheels.reporting.controller;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.rentwheels.reporting.client.DownstreamClients.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.List;
import java.util.function.Supplier;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasRole('ADMIN')")
public class ReportingController {

    public record ApiEnvelope<T>(boolean success, String message, T data, Instant timestamp) {
        static <T> ApiEnvelope<T> ok(T data) { return new ApiEnvelope<>(true, "Success", data, Instant.now()); }
    }

    private final AuthClient authClient;
    private final VehicleStatsClient vehicleClient;
    private final BookingStatsClient bookingClient;
    private final PaymentStatsClient paymentClient;
    private final MaintenanceStatsClient maintenanceClient;

    public ReportingController(AuthClient authClient, VehicleStatsClient vehicleClient,
                               BookingStatsClient bookingClient, PaymentStatsClient paymentClient,
                               MaintenanceStatsClient maintenanceClient) {
        this.authClient = authClient;
        this.vehicleClient = vehicleClient;
        this.bookingClient = bookingClient;
        this.paymentClient = paymentClient;
        this.maintenanceClient = maintenanceClient;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<ApiEnvelope<Map<String, Object>>> dashboard() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("users", safeData(authClient::userStats));
        result.put("fleet", safeData(vehicleClient::fleetStats));
        result.put("bookings", safeData(bookingClient::bookingStats));
        result.put("revenue", safeData(paymentClient::paymentStats));
        result.put("maintenance", safeData(maintenanceClient::maintenanceStats));
        result.put("generatedAt", Instant.now().toString());
        return ResponseEntity.ok(ApiEnvelope.ok(result));
    }

    @GetMapping("/revenue")
    public ResponseEntity<ApiEnvelope<Map<String, Object>>> revenue() {
        return ResponseEntity.ok(ApiEnvelope.ok(safeData(paymentClient::paymentStats)));
    }

    @GetMapping("/utilization")
    public ResponseEntity<ApiEnvelope<Map<String, Object>>> utilization() {
        Map<String, Object> fleet = safeData(vehicleClient::fleetStats);
        long total = toLong(fleet.get("totalVehicles"));
        long busy = toLong(fleet.get("rentedVehicles")) + toLong(fleet.get("reservedVehicles"));
        double utilPct = total == 0 ? 0.0 : Math.round((busy * 1000.0) / total) / 10.0;
        Map<String, Object> out = new LinkedHashMap<>(fleet);
        out.put("utilizationPercent", utilPct);
        return ResponseEntity.ok(ApiEnvelope.ok(out));
    }

    @GetMapping("/export/bookings.csv")
    public ResponseEntity<byte[]> exportBookingsCsv() {
        StringBuilder csv = new StringBuilder("BookingCode,Customer,Vehicle,Pickup,Return,Status,TotalAmount\n");
        for (Map<String, Object> b : extractContent(safeData(() -> bookingClient.listBookings(0, 500)))) {
            csv.append(esc(b.get("bookingCode"))).append(',')
                    .append(esc(b.get("customerName"))).append(',')
                    .append(esc(b.get("vehicleName"))).append(',')
                    .append(esc(b.get("pickupDateTime"))).append(',')
                    .append(esc(b.get("returnDateTime"))).append(',')
                    .append(esc(b.get("status"))).append(',')
                    .append(esc(b.get("totalAmount"))).append('\n');
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"rentwheels-bookings.csv\"")
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/export/revenue.csv")
    public ResponseEntity<byte[]> exportRevenueCsv() {
        StringBuilder csv = new StringBuilder("PaymentRef,BookingCode,Customer,Method,Status,Amount,PaidAt\n");
        for (Map<String, Object> p : extractContent(safeData(() -> paymentClient.listPayments(0, 500)))) {
            csv.append(esc(p.get("paymentReference"))).append(',')
                    .append(esc(p.get("bookingCode"))).append(',')
                    .append(esc(p.get("customerName"))).append(',')
                    .append(esc(p.get("paymentMethod"))).append(',')
                    .append(esc(p.get("status"))).append(',')
                    .append(esc(p.get("amount"))).append(',')
                    .append(esc(p.get("paidAt"))).append('\n');
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"rentwheels-revenue.csv\"")
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/export/summary.pdf")
    public ResponseEntity<byte[]> exportSummaryPdf() {
        Map<String, Object> users = safeData(authClient::userStats);
        Map<String, Object> fleet = safeData(vehicleClient::fleetStats);
        Map<String, Object> bookings = safeData(bookingClient::bookingStats);
        Map<String, Object> revenue = safeData(paymentClient::paymentStats);
        Map<String, Object> maint = safeData(maintenanceClient::maintenanceStats);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
            PdfWriter.getInstance(doc, out);
            doc.open();
            Color navy = new Color(15, 31, 61);
            doc.add(new Paragraph("RentWheels — Executive Business Report", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, navy)));
            doc.add(new Paragraph("Generated at: " + Instant.now(), FontFactory.getFont(FontFactory.HELVETICA, 10, Color.GRAY)));
            doc.add(new Paragraph(" "));

            PdfPTable t = new PdfPTable(new float[]{2.5f, 1.5f});
            t.setWidthPercentage(100);
            addHeader(t, "Metric", navy);
            addHeader(t, "Value", navy);
            addKv(t, "Total Registered Users", users.get("totalUsers"));
            addKv(t, "Total Fleet Vehicles", fleet.get("totalVehicles"));
            addKv(t, "Available Vehicles", fleet.get("availableVehicles"));
            addKv(t, "Rented / Reserved", toLong(fleet.get("rentedVehicles")) + toLong(fleet.get("reservedVehicles")));
            addKv(t, "Total Bookings", bookings.get("totalBookings"));
            addKv(t, "Active Rentals", bookings.get("ACTIVE"));
            addKv(t, "Completed Rentals", bookings.get("COMPLETED"));
            addKv(t, "Gross Revenue (INR)", revenue.get("grossRevenue"));
            addKv(t, "Total Refunds (INR)", revenue.get("totalRefunds"));
            addKv(t, "Net Revenue (INR)", revenue.get("netRevenue"));
            addKv(t, "Active Maintenance Tickets", maint.get("activeMaintenance"));
            addKv(t, "Total Maintenance Spend (INR)", maint.get("totalMaintenanceCost"));
            doc.add(t);
            doc.close();
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"rentwheels-executive-report.pdf\"")
                    .body(out.toByteArray());
        } catch (Exception ex) {
            throw new IllegalStateException("PDF export failed", ex);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> safeData(Supplier<Map<String, Object>> call) {
        try {
            Map<String, Object> resp = call.get();
            if (resp != null && resp.get("data") instanceof Map<?, ?> m) {
                return (Map<String, Object>) m;
            }
        } catch (Exception ignored) {
        }
        return Map.of();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> extractContent(Map<String, Object> pageData) {
        Object c = pageData.get("content");
        return (c instanceof List<?> list) ? (List<Map<String, Object>>) list : List.of();
    }

    private long toLong(Object v) {
        if (v instanceof Number n) return n.longValue();
        try { return v == null ? 0L : Long.parseLong(String.valueOf(v)); } catch (Exception e) { return 0L; }
    }

    private String esc(Object v) {
        String s = v == null ? "" : String.valueOf(v).replace("\"", "\"\"");
        return s.contains(",") || s.contains("\"") ? "\"" + s + "\"" : s;
    }

    private void addHeader(PdfPTable t, String text, Color bg) {
        PdfPCell c = new PdfPCell(new Phrase(text, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.WHITE)));
        c.setBackgroundColor(bg); c.setPadding(8); t.addCell(c);
    }

    private void addKv(PdfPTable t, String key, Object val) {
        PdfPCell c1 = new PdfPCell(new Phrase(key)); c1.setPadding(6);
        PdfPCell c2 = new PdfPCell(new Phrase(val != null ? String.valueOf(val) : "0")); c2.setPadding(6);
        t.addCell(c1); t.addCell(c2);
    }
}
