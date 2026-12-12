package com.KejaPay.service;

import com.KejaPay.dto.request.PayInvoiceRequest;
import com.KejaPay.enums.InvoiceStatus;
import com.KejaPay.model.Invoice;
import com.KejaPay.model.InvoicePaymentAttempt;
import com.KejaPay.model.User;
import com.KejaPay.repository.InvoicePaymentAttemptRepository;
import com.KejaPay.repository.InvoiceRepository;
import com.PaymentKit.config.core.ChargeRequest;
import com.PaymentKit.config.core.PaymentResponse;
import com.PaymentKit.config.core.PaymentRouter;
import com.PaymentKit.config.persistence.PaymentProvider;
import com.PaymentKit.config.persistence.PaymentTransaction;
import com.PaymentKit.config.persistence.PaymentTransactionRepository;
import com.PaymentKit.config.persistence.TransactionStatus;
import com.walter.toolkit.security_starter.exception.ApiException;
import com.walter.toolkit.security_starter.user.CustomUserDetails;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class PaymentServiceImpl implements PaymentService {

    private static final long POLL_COOLDOWN_SECONDS = 5L;

    private final InvoiceRepository invoiceRepository;
    private final PaymentRouter paymentRouter;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final InvoicePaymentAttemptRepository attemptRepository;
    private final Map<String, Instant> lastQueriedAt = new ConcurrentHashMap<>();

    public PaymentServiceImpl(InvoiceRepository invoiceRepository, PaymentRouter paymentRouter, PaymentTransactionRepository paymentTransactionRepository, InvoicePaymentAttemptRepository attemptRepository) {
        this.invoiceRepository = invoiceRepository;
        this.paymentRouter = paymentRouter;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.attemptRepository = attemptRepository;
    }

    @PreAuthorize("hasRole('TENANT')")
    @Transactional
    public PaymentResponse initiateRentPayment(PayInvoiceRequest request) {
        User tenant = getCurrentUser();

        Invoice invoice = invoiceRepository.findById(request.invoiceId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ERR_INVOICE_NOT_FOUND", "Invoice not found"));

        // <--- CHANGED: Null-safe check using invoice.getUser() instead of unit.getTenant()
        if (invoice.getUser() == null || !invoice.getUser().getId().equals(tenant.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ERR_ACCESS_DENIED", "You can only pay your own rent invoices");
        }

        if (invoice.getInvoiceStatus() == InvoiceStatus.PAID) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_INVOICE_ALREADY_PAID", "This invoice has already been paid");
        }

        // <--- CHANGED: Check the latest attempt from InvoicePaymentAttemptRepository without overwriting earlier attempts
        List<InvoicePaymentAttempt> priorAttempts = attemptRepository.findByInvoiceIdOrderByCreatedAtDesc(invoice.getId());
        if (!priorAttempts.isEmpty()) {
            InvoicePaymentAttempt latestAttempt = priorAttempts.get(0);
            paymentTransactionRepository.findByReferenceId(latestAttempt.getReferenceId()).ifPresent(existingTx -> {
                boolean isPending = existingTx.getStatus() == TransactionStatus.PENDING;
                boolean isRecent = existingTx.getCreatedAt() != null
                        && existingTx.getCreatedAt().isAfter(Instant.now().minus(2, ChronoUnit.MINUTES));
                if (isPending && isRecent) {
                    throw new ApiException(
                            HttpStatus.CONFLICT,
                            "ERR_STK_PUSH_IN_PROGRESS",
                            "An M-Pesa payment prompt is already pending for this invoice. Please enter your PIN or wait 2 minutes."
                    );
                }
            });
        }

        String payerPhone = (request.phoneNumber() != null && !request.phoneNumber().isBlank())
                ? request.phoneNumber()
                : tenant.getPhoneNumber();

        String shortRef = "KP" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();

        // <--- CHANGED: Persist a separate InvoicePaymentAttempt record so any earlier prompt paid later still resolves
        attemptRepository.save(InvoicePaymentAttempt.builder()
                .referenceId(shortRef)
                .invoice(invoice)
                .build());

        ChargeRequest chargeRequest = new ChargeRequest(
                PaymentProvider.MPESA,
                shortRef,
                invoice.getAmountDue(),
                "KES",
                payerPhone,
                "RentPayment"
        );

        try {
            return paymentRouter.charge(chargeRequest);
        } catch (IllegalStateException ex) {
            log.error("M-Pesa STK Push failed for ref={}: {}", shortRef, ex.getMessage());
            throw new ApiException(
                    HttpStatus.BAD_GATEWAY,
                    "ERR_PAYMENT_GATEWAY",
                    "M-Pesa service is temporarily unavailable. Please try again shortly."
            );
        }
    }

    @Override
    @PreAuthorize("hasRole('TENANT')")
    @Transactional
    public PaymentResponse checkPaymentStatus(String referenceId) {
        User tenant = getCurrentUser();

        InvoicePaymentAttempt attempt = attemptRepository.findByReferenceId(referenceId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ERR_PAYMENT_NOT_FOUND", "Payment reference not found"));

        Invoice invoice = attempt.getInvoice();
        if (invoice.getUser() == null || !invoice.getUser().getId().equals(tenant.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ERR_ACCESS_DENIED", "You do not have permission to view this payment");
        }

        // <--- CHANGED: In-memory 5-second throttle — returns local ledger status without spamming Daraja
        Instant now = Instant.now();
        lastQueriedAt.entrySet().removeIf(e -> now.minus(5, ChronoUnit.MINUTES).isAfter(e.getValue()));

        PaymentTransaction localTx = paymentTransactionRepository.findByReferenceId(referenceId).orElse(null);
        if (localTx != null && localTx.getStatus() == TransactionStatus.PENDING) {
            Instant lastCheck = lastQueriedAt.get(referenceId);
            if (lastCheck != null && now.isBefore(lastCheck.plusSeconds(POLL_COOLDOWN_SECONDS))) {
                return PaymentResponse.builder()
                        .referenceId(localTx.getReferenceId())
                        .provider(localTx.getProvider())
                        .status(localTx.getStatus())
                        .amount(localTx.getAmount())
                        .currency(localTx.getCurrency())
                        .providerCheckoutId(localTx.getProviderCheckoutId())
                        .providerReceiptNumber(localTx.getProviderReceiptNumber())
                        .nextActionType("WAIT_FOR_PIN")
                        .message("Waiting for M-Pesa PIN confirmation")
                        .build();
            }
            lastQueriedAt.put(referenceId, now);
        }

        try {
            PaymentResponse response = paymentRouter.checkStatus(PaymentProvider.MPESA, referenceId);
            if (response.status() != TransactionStatus.PENDING) {
                lastQueriedAt.remove(referenceId); // <--- ADDED: Clean up throttle entry once finalized
            }
            return response;
        } catch (IllegalStateException ex) {
            // <--- CHANGED: Log raw Daraja error server-side and return generic 502 message
            log.error("M-Pesa status check failed for ref={}: {}", referenceId, ex.getMessage());
            throw new ApiException(
                    HttpStatus.BAD_GATEWAY,
                    "ERR_PAYMENT_GATEWAY",
                    "Unable to verify payment status with M-Pesa right now. Please try again shortly."
            );
        }
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails principal)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "ERR_UNAUTHENTICATED", "Authentication required");
        }
        return (User) principal.user();
    }
}