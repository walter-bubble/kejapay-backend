package com.KejaPay.service;

import com.KejaPay.dto.request.PayInvoiceRequest;
import com.PaymentKit.config.core.PaymentResponse;
import jakarta.validation.Valid;

public interface PaymentService {
    PaymentResponse initiateRentPayment(PayInvoiceRequest request);

    PaymentResponse checkPaymentStatus(String referenceId);
}
