package com.KejaPay.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record PayInvoiceRequest(
        @NotNull(message="Invoice Id is required")
        Long invoiceId,

        @Pattern(regexp = "^254\\d{9}$", message = "Phone number must be in format 2547XXXXXXXX")
        String phoneNumber
) {}
