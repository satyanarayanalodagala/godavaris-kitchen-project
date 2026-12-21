package com.godavariskitchen.service.impl;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.godavariskitchen.entity.PaymentInstallment;
import com.godavariskitchen.entity.PaymentTransaction;

@Service
public class PaymentPdfGeneratorService {

    private static final DateTimeFormatter INDIAN_12HR_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm:ss a");

    @Value("${razorpay.merchant.name:Godavari's Kitchen}")
    private String merchantName;

    @Value("${razorpay.merchant.gstin:29AABCG1234F1Z5}")
    private String merchantGstin;

    @Value("${razorpay.merchant.address:Whitefield Main Road, Pattandur Agrahara, Bengaluru, Karnataka - 560066}")
    private String merchantAddress;

    // ==========================================
    // FEATURE #144: GST TAX INVOICE PDF
    // ==========================================
    public byte[] buildTaxInvoicePdf(PaymentTransaction tx) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(139, 30, 30));
            Font subHeaderFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.DARK_GRAY);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font regularFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
            Font mutedFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.GRAY);

            Paragraph header = new Paragraph(merchantName.toUpperCase() + " — GST TAX INVOICE", titleFont);
            header.setAlignment(Element.ALIGN_CENTER);
            document.add(header);

            Paragraph sub = new Paragraph(
                    merchantAddress + "\nGSTIN: " + merchantGstin + " | SAC/HSN: 996331 (Restaurant & Food Delivery Services)",
                    mutedFont);
            sub.setAlignment(Element.ALIGN_CENTER);
            sub.setSpacingAfter(14);
            document.add(sub);

            // Metadata Table
            PdfPTable metaTable = new PdfPTable(2);
            metaTable.setWidthPercentage(100);
            metaTable.setSpacingAfter(14);

            addMetaCell(metaTable, "Invoice Number: " + tx.getInvoiceNumber(), boldFont);
            addMetaCell(metaTable, "Invoice Date: " + formatTime(tx.getCreatedAt()), regularFont);
            addMetaCell(metaTable, "Transaction Ref: " + tx.getInternalTransactionRef(), regularFont);
            addMetaCell(metaTable, "Order Ref: " + tx.getOrderType() + " #" + tx.getReferenceOrderId(), regularFont);
            addMetaCell(metaTable, "Billed To: " + tx.getCustomerName(), boldFont);
            addMetaCell(metaTable, "Phone / Email: " + tx.getCustomerPhone() + " | " + tx.getCustomerEmail(), regularFont);
            addMetaCell(metaTable, "Payment Status: " + tx.getStatus(), boldFont);
            addMetaCell(metaTable, "Razorpay Order ID: " + (tx.getRazorpayOrderId() != null ? tx.getRazorpayOrderId() : "N/A"), regularFont);
            document.add(metaTable);

            // GST Itemized Breakdown Table
            PdfPTable amountTable = new PdfPTable(2);
            amountTable.setWidthPercentage(100);
            amountTable.setSpacingAfter(16);

            addTableHeader(amountTable, "Description", boldFont);
            addTableHeader(amountTable, "Amount (INR)", boldFont);

            addLineRow(amountTable, "Food & Order Taxable Value (" + tx.getOrderType() + " #" + tx.getReferenceOrderId() + ")",
                    "Rs. " + tx.getTaxableAmount().toPlainString(), regularFont);
            addLineRow(amountTable, "CGST @ 2.5%", "Rs. " + tx.getCgstAmount().toPlainString(), regularFont);
            addLineRow(amountTable, "SGST @ 2.5%", "Rs. " + tx.getSgstAmount().toPlainString(), regularFont);
            addLineRow(amountTable, "Grand Total (Incl. GST)", "Rs. " + tx.getTotalOrderAmount().toPlainString(), boldFont);
            addLineRow(amountTable, "Total Amount Paid", "Rs. " + tx.getAmountPaid().toPlainString(), boldFont);
            addLineRow(amountTable, "Balance Due", "Rs. " + tx.getBalanceDue().toPlainString(), regularFont);

            if (tx.getTotalRefundedAmount() != null && tx.getTotalRefundedAmount().signum() > 0) {
                addLineRow(amountTable, "Total Refunded", "Rs. " + tx.getTotalRefundedAmount().toPlainString(), regularFont);
            }
            document.add(amountTable);

            Paragraph footer = new Paragraph(
                    "Generated on: " + LocalDateTime.now().format(INDIAN_12HR_FORMATTER)
                            + "\nThis is a computer-generated GST Tax Invoice by " + merchantName + ". No physical signature required.",
                    mutedFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF Tax Invoice: " + e.getMessage(), e);
        }
    }

    // ==========================================
    // FEATURE #147: OFFICIAL PAYMENT RECEIPT PDF
    // ==========================================
    public byte[] buildPaymentReceiptPdf(PaymentTransaction tx) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 17, new Color(22, 101, 52));
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font regularFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
            Font mutedFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.GRAY);

            Paragraph header = new Paragraph(merchantName.toUpperCase() + " — OFFICIAL PAYMENT RECEIPT", titleFont);
            header.setAlignment(Element.ALIGN_CENTER);
            document.add(header);

            Paragraph sub = new Paragraph(merchantAddress + "\nGSTIN: " + merchantGstin, mutedFont);
            sub.setAlignment(Element.ALIGN_CENTER);
            sub.setSpacingAfter(14);
            document.add(sub);

            PdfPTable receiptTable = new PdfPTable(2);
            receiptTable.setWidthPercentage(100);
            receiptTable.setSpacingAfter(14);

            addLineRow(receiptTable, "Receipt Number", tx.getReceiptNumber() != null ? tx.getReceiptNumber() : "PENDING-" + tx.getInvoiceNumber(), boldFont);
            addLineRow(receiptTable, "Invoice Number", tx.getInvoiceNumber(), regularFont);
            addLineRow(receiptTable, "Transaction Reference", tx.getInternalTransactionRef(), regularFont);
            addLineRow(receiptTable, "Customer Name", tx.getCustomerName() + " (ID #" + tx.getCustomerId() + ")", regularFont);
            addLineRow(receiptTable, "Payment Mode", tx.getPaymentMode().name(), boldFont);
            addLineRow(receiptTable, "Payment Status", tx.getStatus().name(), boldFont);
            addLineRow(receiptTable, "Razorpay Order ID", tx.getRazorpayOrderId() != null ? tx.getRazorpayOrderId() : "N/A", regularFont);
            addLineRow(receiptTable, "Razorpay Payment ID", tx.getRazorpayPaymentId() != null ? tx.getRazorpayPaymentId() : "N/A", regularFont);
            addLineRow(receiptTable, "HMAC-SHA256 Verified", Boolean.TRUE.equals(tx.getSignatureVerified()) ? "VERIFIED" : "UNVERIFIED", boldFont);
            addLineRow(receiptTable, "Paid Timestamp", formatTime(tx.getPaidAt()), regularFont);
            addLineRow(receiptTable, "Total Order Amount", "Rs. " + tx.getTotalOrderAmount().toPlainString(), regularFont);
            addLineRow(receiptTable, "Amount Received", "Rs. " + tx.getAmountPaid().toPlainString(), boldFont);
            addLineRow(receiptTable, "Remaining Balance", "Rs. " + tx.getBalanceDue().toPlainString(), regularFont);
            document.add(receiptTable);

            if (tx.getInstallments() != null && !tx.getInstallments().isEmpty()) {
                Paragraph instTitle = new Paragraph("Installment / Split Payment Ledger:", boldFont);
                instTitle.setSpacingAfter(6);
                document.add(instTitle);

                PdfPTable instTable = new PdfPTable(4);
                instTable.setWidthPercentage(100);
                instTable.setSpacingAfter(14);
                addTableHeader(instTable, "#", boldFont);
                addTableHeader(instTable, "Mode", boldFont);
                addTableHeader(instTable, "Amount", boldFont);
                addTableHeader(instTable, "Paid At", boldFont);

                for (PaymentInstallment inst : tx.getInstallments()) {
                    addLineRow(instTable, String.valueOf(inst.getInstallmentNumber()), regularFont);
                    addLineRow(instTable, inst.getPaymentMode().name(), regularFont);
                    addLineRow(instTable, "Rs. " + inst.getAmount().toPlainString(), regularFont);
                    addLineRow(instTable, formatTime(inst.getPaidAt()), regularFont);
                }
                document.add(instTable);
            }

            Paragraph footer = new Paragraph(
                    "Thank you for dining with " + merchantName + "!\nReceipt Downloaded: "
                            + LocalDateTime.now().format(INDIAN_12HR_FORMATTER),
                    mutedFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Payment Receipt PDF: " + e.getMessage(), e);
        }
    }

    private void addMetaCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(6);
        cell.setBorderColor(Color.LIGHT_GRAY);
        table.addCell(cell);
    }

    private void addTableHeader(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(new Color(243, 244, 246));
        cell.setPadding(7);
        table.addCell(cell);
    }

    private void addLineRow(PdfPTable table, String label, String value, Font font) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, font));
        c1.setPadding(6);
        table.addCell(c1);

        PdfPCell c2 = new PdfPCell(new Phrase(value, font));
        c2.setPadding(6);
        table.addCell(c2);
    }

    private void addLineRow(PdfPTable table, String value, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(value, font));
        cell.setPadding(5);
        table.addCell(cell);
    }

    private String formatTime(LocalDateTime dt) {
        return dt != null ? dt.format(INDIAN_12HR_FORMATTER) : "N/A";
    }
}