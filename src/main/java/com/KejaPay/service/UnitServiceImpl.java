package com.KejaPay.service;

import com.KejaPay.dto.request.AssignUnitRequest;
import com.KejaPay.dto.request.CreateUnit;
import com.KejaPay.dto.response.UnitResponse;
import com.KejaPay.enums.Role;
import com.KejaPay.enums.UnitStatus;
import com.KejaPay.model.Unit;
import com.KejaPay.model.User;
import com.KejaPay.repository.InvoiceRepository;
import com.KejaPay.repository.UnitRepository;
import com.KejaPay.repository.UserRepository;
import com.walter.toolkit.security_starter.exception.ApiException;
import com.walter.toolkit.security_starter.user.CustomUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class UnitServiceImpl implements UnitService {

    private final UnitRepository unitRepository;
    private final UserRepository userRepository;
    private final InvoiceRepository invoiceRepository;

    public UnitServiceImpl(UnitRepository unitRepository, UserRepository userRepository, InvoiceRepository invoiceRepository){
        this.unitRepository = unitRepository;
        this.userRepository = userRepository;
        this.invoiceRepository = invoiceRepository;
    }

    @Override
    @PreAuthorize("hasRole('LANDLORD')")
    @Transactional
    public UnitResponse createVacancy(CreateUnit createUnit) {
        User landlord = getCurrentUser();
        if (unitRepository.existsByLandlordIdAndPropertyNameAndUnitNumber(
                landlord.getId(),
                createUnit.propertyName().trim(),
                createUnit.unitNumber().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_UNIT_EXISTS", "Room already exists in the property"); // <--- CHANGED: UPPER_SNAKE error code
        }
        Unit unit = Unit.builder()
                .unitNumber(createUnit.unitNumber().trim())
                .propertyName(createUnit.propertyName().trim())
                .monthlyRent(createUnit.monthlyRent())
                .unitStatus(UnitStatus.VACANT)
                .landlord(landlord)
                .build();
        return mapToResponse(unitRepository.save(unit), true);
    }

    @Override
    @PreAuthorize("hasAnyRole('LANDLORD','TENANT')")
    @Transactional(readOnly = true)
    public List<UnitResponse> getAllUnits(UnitStatus status) {
        User currentUser = getCurrentUser();
        if (currentUser.getRole() == Role.LANDLORD) {
            List<Unit> units = (status != null)
                    ? unitRepository.findByLandlordIdAndUnitStatus(currentUser.getId(), status)
                    : unitRepository.findByLandlordId(currentUser.getId());
            return units.stream()
                    .map(unit -> mapToResponse(unit, true))
                    .toList();
        }
        // <--- CHANGED: Tenants default to browsing VACANT rooms only (protects occupied rooms from scraping)
        List<Unit> vacantUnits = unitRepository.findByUnitStatus(UnitStatus.VACANT);
        return vacantUnits.stream()
                .map(unit -> mapToResponse(unit, false))
                .toList();
    }

    // <--- ADDED: GET /api/units/{id}
    @Override
    @PreAuthorize("hasAnyRole('LANDLORD','TENANT')")
    @Transactional(readOnly = true)
    public UnitResponse getUnitById(Long unitId) {
        User currentUser = getCurrentUser();
        Unit unit = unitRepository.findById(unitId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ERR_UNIT_NOT_FOUND", "Unit not found"));

        boolean isLandlordOwner = unit.getLandlord().getId().equals(currentUser.getId());
        boolean isAssignedTenant = unit.getTenant() != null && unit.getTenant().getId().equals(currentUser.getId());

        if (!isLandlordOwner && !isAssignedTenant && unit.getUnitStatus() != UnitStatus.VACANT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ERR_ACCESS_DENIED", "You do not have permission to view this unit");
        }
        return mapToResponse(unit, isLandlordOwner || isAssignedTenant);
    }

    // <--- ADDED: GET /api/units/my-unit — returns the logged-in tenant's assigned room(s)
    @Override
    @PreAuthorize("hasRole('TENANT')")
    @Transactional(readOnly = true)
    public List<UnitResponse> getMyUnits() {
        User tenant = getCurrentUser();
        return unitRepository.findByTenantId(tenant.getId()).stream()
                .map(unit -> mapToResponse(unit, true))
                .toList();
    }

    // <--- ADDED: PUT /api/units/{id} — update room details
    @Override
    @PreAuthorize("hasRole('LANDLORD')")
    @Transactional
    public UnitResponse updateUnit(Long unitId, CreateUnit updateRequest) {
        User landlord = getCurrentUser();
        Unit unit = getOwnedUnit(unitId, landlord);

        unit.setUnitNumber(updateRequest.unitNumber().trim());
        unit.setPropertyName(updateRequest.propertyName().trim());
        unit.setMonthlyRent(updateRequest.monthlyRent());

        return mapToResponse(unitRepository.save(unit), true);
    }

    // <--- ADDED: DELETE /api/units/{id} — only allowed if the unit has no invoices
    @Override
    @PreAuthorize("hasRole('LANDLORD')")
    @Transactional
    public void deleteUnit(Long unitId) {
        User landlord = getCurrentUser();
        Unit unit = getOwnedUnit(unitId, landlord);

        if (unit.getUnitStatus() == UnitStatus.OCCUPIED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_UNIT_OCCUPIED", "Vacate the unit before deleting it");
        }
        if (invoiceRepository.existsByUnitId(unitId)) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_UNIT_HAS_INVOICES", "Cannot delete a unit that has existing invoices");
        }
        unitRepository.delete(unit);
    }

    @Override
    @PreAuthorize("hasRole('LANDLORD')")
    @Transactional
    public UnitResponse assignUnits(Long unitId, Long tenantId) {
        User landlord = getCurrentUser();
        Unit unit = getOwnedUnit(unitId, landlord);

        User tenant = userRepository.findById(tenantId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ERR_TENANT_NOT_FOUND", "Tenant not found"));

        return completeAssignment(unit, tenant);
    }

    // <--- ADDED: PUT /api/units/{unitId}/assign — assign tenant by email or phone number
    @Override
    @PreAuthorize("hasRole('LANDLORD')")
    @Transactional
    public UnitResponse assignUnitByIdentifier(Long unitId, AssignUnitRequest request) {
        User landlord = getCurrentUser();
        Unit unit = getOwnedUnit(unitId, landlord);

        String trimmed = request.tenantIdentifier().trim();
        User tenant = userRepository.findByEmailAddressOrPhoneNumber(trimmed.toLowerCase(Locale.ROOT), trimmed)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ERR_TENANT_NOT_FOUND", "No user found with that email or phone number"));

        return completeAssignment(unit, tenant);
    }

    // <--- ADDED: PUT /api/units/{unitId}/vacate — unassign tenant and flip back to VACANT
    @Override
    @PreAuthorize("hasRole('LANDLORD')")
    @Transactional
    public UnitResponse vacateUnit(Long unitId) {
        User landlord = getCurrentUser();
        Unit unit = getOwnedUnit(unitId, landlord);

        if (unit.getUnitStatus() == UnitStatus.VACANT) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_UNIT_ALREADY_VACANT", "Unit is already vacant");
        }

        unit.setTenant(null);
        unit.setUnitStatus(UnitStatus.VACANT);
        return mapToResponse(unitRepository.save(unit), true);
    }

    private UnitResponse completeAssignment(Unit unit, User tenant) {
        if (unit.getUnitStatus() != UnitStatus.VACANT) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_UNIT_OCCUPIED", "This unit is already occupied");
        }
        if (tenant.getRole() != Role.TENANT) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_INVALID_ROLE", "Selected user is not a tenant");
        }
        // <--- ADDED: Policy rule — one active unit per tenant
        if (unitRepository.existsByTenantId(tenant.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_TENANT_ALREADY_ASSIGNED", "Tenant is already assigned to another unit");
        }
        unit.setTenant(tenant);
        unit.setUnitStatus(UnitStatus.OCCUPIED);
        return mapToResponse(unitRepository.save(unit), true);
    }

    private Unit getOwnedUnit(Long unitId, User landlord) {
        Unit unit = unitRepository.findById(unitId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ERR_UNIT_NOT_FOUND", "Unit not found"));
        if (!unit.getLandlord().getId().equals(landlord.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ERR_ACCESS_DENIED", "You do not own this unit");
        }
        return unit;
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails principal)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "ERR_UNAUTHENTICATED", "Authentication required");
        }
        return (User) principal.user();
    }

    private UnitResponse mapToResponse(Unit unit, boolean includeTenantDetails) {
        boolean showTenant = includeTenantDetails && unit.getTenant() != null;
        return new UnitResponse(
                unit.getId(),
                unit.getUnitNumber(),
                unit.getPropertyName(),
                unit.getMonthlyRent(),
                unit.getUnitStatus(),
                unit.getLandlord().getFullName(),  // <--- ADDED: Landlord name
                unit.getLandlord().getPhoneNumber(),
                showTenant ? unit.getTenant().getFullName() : null,
                showTenant ? unit.getTenant().getPhoneNumber() : null
        );
    }
}
