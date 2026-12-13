package com.KejaPay.dto.response;

import com.KejaPay.enums.RoomType;
import com.KejaPay.enums.UnitStatus;

import java.math.BigDecimal;

public record UnitResponse(
        Long id,
        String unitNumber,
        String propertyName,
        String location,
        String description,
        BigDecimal monthlyRent,
        RoomType roomType,
        String photoUrl,
        UnitStatus status,
        String landlordName,
        String landlordPhone,
        String tenantName,
        String tenantPhone
) {}
