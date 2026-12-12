package com.KejaPay.dto.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public record GenerateInvoicesRequest(
        @NotBlank
        @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "Billing month must be YYYY-MM")
        String billingMonth,

        @NotNull(message = "Due date is required")
        LocalDate dueDate
) {}
