package com.KejaPay.controller;

import com.KejaPay.dto.request.Register;
import com.KejaPay.dto.response.UserResponse;
import com.KejaPay.service.RegistrationService;
import com.walter.toolkit.security_starter.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("auth/register")
    public ResponseEntity<ApiResponse<UserResponse>> apply(@Valid @RequestBody Register register){
        UserResponse response = registrationService.apply(register);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Account created Successfully",response));
    }
    @GetMapping("/auth/me")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser() {
        return ResponseEntity.ok(ApiResponse.success("User profile fetched", registrationService.getCurrentUserProfile()));
    }

    @GetMapping("/users/tenants")
    public ResponseEntity<ApiResponse<List<UserResponse>>> searchTenants(
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(ApiResponse.success("Tenants fetched", registrationService.searchTenants(search)));
    }
}
