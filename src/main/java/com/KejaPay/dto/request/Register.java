package com.KejaPay.dto.request;

import com.KejaPay.enums.Role;
import com.walter.toolkit.security_starter.validation.StrongPassword;
import jakarta.validation.constraints.*;

public record Register(
        @NotBlank
        @Size(max=50,message = "Full name must not exceed 50 characters")
        String fullName,

        @Email
        @NotBlank
        @Size(max=120,message = "Email must not exceed 120 characters")
        String emailAddress,

        @NotBlank
        @Pattern(regexp="^254[17]\\d{8}$",message = "phone number must be in this format 2547xxxxxxxx")
        String phoneNumber,

        @NotBlank
        @StrongPassword
        String password,

        @NotBlank
        @Size(min = 5, max = 20, message = "National ID must be between 5 and 20 characters")
        String nationalId,

        @NotNull
        Role role
) {}
