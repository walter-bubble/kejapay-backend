package com.KejaPay.service;

import com.KejaPay.dto.request.Register;
import com.KejaPay.dto.response.UserResponse;
import com.KejaPay.enums.Role;
import com.KejaPay.model.User;
import com.KejaPay.repository.UserRepository;
import com.walter.toolkit.security_starter.exception.ApiException;
import com.walter.toolkit.security_starter.user.CustomUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class RegistrationServiceImpl implements RegistrationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistrationServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public UserResponse apply(Register register) {
        String normalizedEmail = register.emailAddress().trim().toLowerCase(Locale.ROOT);
        String trimmedNationalId = register.nationalId().trim();
        if (userRepository.existsByEmailAddress(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_EMAIL_EXISTS", "Email is already registered");
        }
        if (userRepository.existsByPhoneNumber(register.phoneNumber())) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_PHONE_EXISTS", "Phone number is already registered");
        }

        if (userRepository.existsByNationalId(trimmedNationalId)) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_NATIONAL_ID_EXISTS", "National ID is already registered");
        }

        User user = User.builder()
                .fullName(register.fullName().trim())
                .emailAddress(normalizedEmail)
                .phoneNumber(register.phoneNumber())
                .password(passwordEncoder.encode(register.password()))
                .nationalId(trimmedNationalId)
                .role(register.role())
                .build();

        return mapToResponse(userRepository.save(user));
    }
    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUserProfile() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails principal)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "ERR_UNAUTHORIZED", "Authentication required");
        }
        User user = (User) principal.user();
        return mapToResponse(user);
    }


    @Override
    @PreAuthorize("hasRole('LANDLORD')")
    @Transactional(readOnly = true)
    public List<UserResponse> searchTenants(String search) {
        List<User> tenants = (search != null && !search.isBlank())
                ? userRepository.searchUsersByRole(Role.TENANT, search.trim())
                : userRepository.findByRoleOrderByFullNameAsc(Role.TENANT);

        return tenants.stream()
                .map(this::mapToResponse)
                .toList();
    }

    private UserResponse mapToResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmailAddress(),
                user.getPhoneNumber(),
                user.getRole()
        );
    }
}