package com.KejaPay;
import com.KejaPay.enums.InvoiceStatus;
import com.KejaPay.model.Invoice;
import com.KejaPay.model.InvoicePaymentAttempt;
import com.KejaPay.repository.InvoicePaymentAttemptRepository;
import com.KejaPay.repository.InvoiceRepository;
import com.KejaPay.service.PaymentEventListener;
import com.PaymentKit.config.core.PaymentEvent;
import com.PaymentKit.config.persistence.PaymentProvider;
import com.PaymentKit.config.persistence.TransactionStatus;
import com.PaymentKit.config.persistence.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class PaymentEventListenerTest {
    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private InvoicePaymentAttemptRepository attemptRepository;

    @InjectMocks
    private PaymentEventListener listener;

    private Invoice unpaidInvoice;

    @BeforeEach
    void setUp() {
        unpaidInvoice = Invoice.builder()
                .id(1L)
                .invoiceNumber("INV-2026-12-AN-87-3")
                .amountDue(new BigDecimal("9500.00"))
                .invoiceStatus(InvoiceStatus.UNPAID)
                .build();
    }

    @Test
    void failedEvent_mustNotMarkInvoicePaid() {
        PaymentEvent failedEvent = new PaymentEvent(
                "KP1234567890", PaymentProvider.MPESA, TransactionType.STK_PUSH,
                TransactionStatus.FAILED, new BigDecimal("9500.00"), "KES",
                "KP1234567890", null, "Request cancelled by user"
        );

        listener.handlePaymentEvent(failedEvent);

        assertEquals(InvoiceStatus.UNPAID, unpaidInvoice.getInvoiceStatus());
        assertNull(unpaidInvoice.getPaidAt());
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void underpaidCompletedEvent_mustNotMarkInvoicePaid() {
        when(attemptRepository.findByReferenceId("KP1234567890"))
                .thenReturn(Optional.of(InvoicePaymentAttempt.builder().referenceId("KP1234567890").invoice(unpaidInvoice).build()));

        PaymentEvent underpaidEvent = new PaymentEvent(
                "KP1234567890", PaymentProvider.MPESA, TransactionType.STK_PUSH,
                TransactionStatus.COMPLETED, new BigDecimal("500.00"), "KES",
                "KP1234567890", "SH123ABC45", null
        );

        listener.handlePaymentEvent(underpaidEvent);

        assertEquals(InvoiceStatus.UNPAID, unpaidInvoice.getInvoiceStatus());
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void validCompletedEvent_marksInvoicePaidAndSavesReceipt() {
        when(attemptRepository.findByReferenceId("KP1234567890"))
                .thenReturn(Optional.of(InvoicePaymentAttempt.builder().referenceId("KP1234567890").invoice(unpaidInvoice).build()));

        PaymentEvent completedEvent = new PaymentEvent(
                "KP1234567890", PaymentProvider.MPESA, TransactionType.STK_PUSH,
                TransactionStatus.COMPLETED, new BigDecimal("9500.00"), "KES",
                "KP1234567890", "SH123ABC45", null
        );

        listener.handlePaymentEvent(completedEvent);

        assertEquals(InvoiceStatus.PAID, unpaidInvoice.getInvoiceStatus());
        assertEquals("SH123ABC45", unpaidInvoice.getMpesaReceiptNumber());
        assertNotNull(unpaidInvoice.getPaidAt());
        verify(invoiceRepository).save(unpaidInvoice);
    }
}
