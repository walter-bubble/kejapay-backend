package com.KejaPay.service;

import com.KejaPay.enums.InvoiceStatus;
import com.KejaPay.model.Invoice;
import com.KejaPay.model.InvoicePaymentAttempt;
import com.KejaPay.repository.InvoicePaymentAttemptRepository;
import com.KejaPay.repository.InvoiceRepository;
import com.PaymentKit.config.core.PaymentEvent;
import com.PaymentKit.config.persistence.TransactionStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventListener {

    private final InvoiceRepository invoiceRepository;
    private final InvoicePaymentAttemptRepository attemptRepository; // <--- ADDED: Resolves any STK attempt to its Invoice

    @EventListener
    @Transactional
    public void handlePaymentEvent(PaymentEvent event) {
        if (event.status() == TransactionStatus.FAILED) {
            log.warn("Payment FAILED for ref={} reason={}", event.referenceId(), event.failureReason());
            return;
        }

        if (event.status() != TransactionStatus.COMPLETED) {
            log.info("Payment status={} for ref={}", event.status(), event.referenceId());
            return;
        }

        // <--- CHANGED: Look up via InvoicePaymentAttemptRepository first, fallback to C2B invoiceNumber
        Optional<Invoice> invoiceOpt = attemptRepository.findByReferenceId(event.referenceId())
                .map(InvoicePaymentAttempt::getInvoice)
                .or(() -> invoiceRepository.findByInvoiceNumber(event.accountReference()));

        invoiceOpt.ifPresentOrElse(invoice -> {
            // Verify callback amount (extracted from Safaricom CallbackMetadata) covers amountDue
            if (event.amount() == null || event.amount().compareTo(invoice.getAmountDue()) < 0) {
                log.error("Amount mismatch for invoice {}: paid={}, expected={}",
                        invoice.getInvoiceNumber(), event.amount(), invoice.getAmountDue());
                return;
            }

            if (invoice.getInvoiceStatus() != InvoiceStatus.PAID) {
                invoice.setInvoiceStatus(InvoiceStatus.PAID);
                invoice.setPaidAt(LocalDateTime.now(ZoneId.of("Africa/Nairobi")));
                if (event.providerReceiptNumber() != null && !event.providerReceiptNumber().isBlank()) {
                    invoice.setMpesaReceiptNumber(event.providerReceiptNumber());
                }
                invoiceRepository.save(invoice);
                log.info("Invoice {} marked PAID (M-Pesa Receipt: {})",
                        invoice.getInvoiceNumber(), event.providerReceiptNumber());
            } else if (invoice.getMpesaReceiptNumber() == null
                    && event.providerReceiptNumber() != null
                    && !event.providerReceiptNumber().isBlank()) {
                invoice.setMpesaReceiptNumber(event.providerReceiptNumber());
                invoiceRepository.save(invoice);
                log.info("Backfilled M-Pesa Receipt {} for already PAID invoice {}",
                        event.providerReceiptNumber(), invoice.getInvoiceNumber());
            }
        }, () -> log.warn("Received completed payment for unknown reference: {}", event.referenceId()));
    }
}