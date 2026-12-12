package com.KejaPay.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CreateUnit(
        @NotBlank
        String unitNumber,

        @NotBlank
        String propertyName,

        @NotNull
        @Positive
        BigDecimal monthlyRent

) {}
