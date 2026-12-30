package com.rentwheels.reporting.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.Map;

public final class DownstreamClients {
    private DownstreamClients() {}

    @FeignClient(name = "auth-service")
    public interface AuthClient {
        @GetMapping("/api/auth/users/stats")
        Map<String, Object> userStats();
    }

    @FeignClient(name = "vehicle-service")
    public interface VehicleStatsClient {
        @GetMapping("/api/vehicles/stats")
        Map<String, Object> fleetStats();
    }

    @FeignClient(name = "booking-service")
    public interface BookingStatsClient {
        @GetMapping("/api/bookings/stats")
        Map<String, Object> bookingStats();

        @GetMapping("/api/bookings")
        Map<String, Object> listBookings(@RequestParam("page") int page, @RequestParam("size") int size);
    }

    @FeignClient(name = "payment-service")
    public interface PaymentStatsClient {
        @GetMapping("/api/payments/stats")
        Map<String, Object> paymentStats();

        @GetMapping("/api/payments")
        Map<String, Object> listPayments(@RequestParam("page") int page, @RequestParam("size") int size);
    }

    @FeignClient(name = "maintenance-service")
    public interface MaintenanceStatsClient {
        @GetMapping("/api/maintenance/stats")
        Map<String, Object> maintenanceStats();
    }
}
