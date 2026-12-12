package com.KejaPay.dto.response;

import com.KejaPay.enums.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record InvoiceResponse(
        Long id,
        String invoiceNumber,
        String billingMonth,
        String unitNumber,
        String propertyName,
        String tenantName,
        BigDecimal amountDue,
        LocalDate dueDate,
        InvoiceStatus status,
        LocalDateTime paidAt
) {}
