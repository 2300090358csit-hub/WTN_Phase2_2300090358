package com.rentwheels.payment.repository;

import com.rentwheels.payment.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findFirstByBookingIdOrderByIssuedAtDesc(Long bookingId);
}
