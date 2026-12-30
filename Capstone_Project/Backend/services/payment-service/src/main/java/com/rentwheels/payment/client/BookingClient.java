package com.rentwheels.payment.client;

import com.rentwheels.payment.dto.ApiResponse;
import feign.RequestInterceptor;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;

@FeignClient(name = "booking-service", configuration = BookingClient.FeignAuthConfig.class)
public interface BookingClient {

    @GetMapping("/api/bookings/{id}")
    ApiResponse<BookingSummary> getBooking(@PathVariable("id") Long id);

    record BookingSummary(
            Long id, String bookingCode, Long customerId, String customerName, String customerEmail,
            Long vehicleId, String vehicleName, String status,
            BigDecimal baseAmount, BigDecimal seasonalAdjustment, BigDecimal discountAmount,
            BigDecimal taxAmount, BigDecimal securityDeposit, BigDecimal lateFee,
            BigDecimal extraKmCharge, BigDecimal fuelCharge, BigDecimal damageCharge,
            BigDecimal totalAmount
    ) {}

    class FeignAuthConfig {
        @Bean
        public RequestInterceptor forwardBearerToken() {
            return template -> {
                var attrs = RequestContextHolder.getRequestAttributes();
                if (attrs instanceof ServletRequestAttributes sra) {
                    String auth = sra.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                    if (auth != null) {
                        template.header(HttpHeaders.AUTHORIZATION, auth);
                    }
                }
            };
        }
    }
}
