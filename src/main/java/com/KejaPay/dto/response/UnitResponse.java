package com.KejaPay.dto.response;

import com.KejaPay.enums.UnitStatus;

import java.math.BigDecimal;

public record UnitResponse(
        Long id,
        String unitNumber,
        String propertyName,
        BigDecimal monthlyRent,
        UnitStatus status,
        String landlordName,
        String landlordPhone,
        String tenantName,
        String tenantPhone
) {}
