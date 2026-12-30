package com.rentwheels.payment.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.rentwheels.payment.entity.Invoice;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
public class InvoicePdfService {

    private static final Color NAVY = new Color(15, 31, 61);
    private static final Color LIGHT = new Color(241, 245, 249);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a").withZone(ZoneId.of("Asia/Kolkata"));

    public byte[] generateInvoicePdf(Invoice inv) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, NAVY);
            Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.GRAY);
            Font headFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.WHITE);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.DARK_GRAY);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);

            Paragraph brand = new Paragraph("RentWheels", brandFont);
            doc.add(brand);
            doc.add(new Paragraph("Tax Invoice — Vehicle Rental Management System", subFont));
            doc.add(new Paragraph(" "));

            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.addCell(noBorder("Invoice No: " + inv.getInvoiceNumber(), boldFont));
            meta.addCell(noBorder("Date: " + FMT.format(inv.getIssuedAt()), bodyFont));
            meta.addCell(noBorder("Booking Code: " + inv.getBookingCode(), bodyFont));
            meta.addCell(noBorder("Payment Ref: " + inv.getPayment().getPaymentReference(), bodyFont));
            meta.addCell(noBorder("Customer: " + inv.getCustomerName(), bodyFont));
            meta.addCell(noBorder("Email: " + inv.getCustomerEmail(), bodyFont));
            meta.addCell(noBorder("Vehicle: " + inv.getVehicleName(), bodyFont));
            meta.addCell(noBorder("Payment Status: " + inv.getPayment().getStatus(), boldFont));
            doc.add(meta);
            doc.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(new float[]{3f, 1.5f});
            table.setWidthPercentage(100);
            table.addCell(headerCell("Description", headFont));
            table.addCell(headerCell("Amount (INR)", headFont));

            addRow(table, "Rental Subtotal (incl. seasonal adj.)", inv.getSubtotal(), bodyFont, false);
            addRow(table, "Coupon Discount", inv.getDiscountAmount().negate(), bodyFont, true);
            addRow(table, "Taxes (GST)", inv.getTaxAmount(), bodyFont, false);
            addRow(table, "Refundable Security Deposit", inv.getDepositAmount(), bodyFont, true);
            if (inv.getExtraCharges().compareTo(BigDecimal.ZERO) > 0) {
                addRow(table, "Extra Charges (Late / KM / Fuel / Damage)", inv.getExtraCharges(), bodyFont, false);
            }

            PdfPCell totalLabel = new PdfPCell(new Phrase("Total Paid", boldFont));
            totalLabel.setPadding(8);
            totalLabel.setBackgroundColor(LIGHT);
            table.addCell(totalLabel);

            PdfPCell totalVal = new PdfPCell(new Phrase("₹ " + inv.getTotalAmount().toPlainString(), boldFont));
            totalVal.setPadding(8);
            totalVal.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totalVal.setBackgroundColor(LIGHT);
            table.addCell(totalVal);

            doc.add(table);
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Thank you for riding with RentWheels! Security deposits are refunded post return inspection.", subFont));
            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate invoice PDF", ex);
        }
    }

    private PdfPCell noBorder(String text, Font f) {
        PdfPCell c = new PdfPCell(new Phrase(text, f));
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(4);
        return c;
    }

    private PdfPCell headerCell(String text, Font f) {
        PdfPCell c = new PdfPCell(new Phrase(text, f));
        c.setBackgroundColor(NAVY);
        c.setPadding(8);
        return c;
    }

    private void addRow(PdfPTable table, String label, BigDecimal amount, Font f, boolean shaded) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, f));
        PdfPCell c2 = new PdfPCell(new Phrase("₹ " + amount.toPlainString(), f));
        c1.setPadding(7); c2.setPadding(7);
        c2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        if (shaded) { c1.setBackgroundColor(LIGHT); c2.setBackgroundColor(LIGHT); }
        table.addCell(c1);
        table.addCell(c2);
    }
}
