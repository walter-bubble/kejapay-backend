package com.KejaPay.dto.request;

import com.KejaPay.enums.RoomType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateUnit(
        @NotBlank
        String unitNumber,

        @NotBlank
        String propertyName,

        @NotNull
        @Positive
        BigDecimal monthlyRent,

        @NotBlank(message = "Location is required")
        @Size(max=150)
        String location,

        @Size(max=2500)
        String description,

        @NotNull(message="Room type is required")
        RoomType roomType
) {}
