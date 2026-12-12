package com.KejaPay.dto.response;

import com.KejaPay.enums.Role;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        String phoneNumber,
        Role role
) {}
