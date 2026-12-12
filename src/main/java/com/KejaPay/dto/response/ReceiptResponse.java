package com.KejaPay.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReceiptResponse(
        String receiptNumber,
        boolean confirmedViaQuery,
        String invoiceNumber,
        String billingMonth,
        String propertyName,
        String unitNumber,
        String tenantName,
        String tenantPhone,
        BigDecimal amountPaid,
        String currency,
        LocalDateTime paidAt
) {}
