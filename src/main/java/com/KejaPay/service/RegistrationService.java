package com.KejaPay.service;

import com.KejaPay.dto.request.Register;
import com.KejaPay.dto.response.UserResponse;

import java.util.List;

public interface RegistrationService {
    UserResponse apply(Register register);
    UserResponse getCurrentUserProfile();
    List<UserResponse> searchTenants(String search);
}
