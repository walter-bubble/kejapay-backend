package com.KejaPay.dto.request;

import jakarta.validation.constraints.NotBlank;

public record AssignUnitRequest(
        @NotBlank(message = "Tenant email or phone number is required")
        String tenantIdentifier
) {}
