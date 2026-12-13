package com.KejaPay.service;

import com.KejaPay.dto.request.AssignUnitRequest;
import com.KejaPay.dto.request.CreateUnit;
import com.KejaPay.dto.response.NotificationResponse;
import com.KejaPay.dto.response.UnitResponse;
import com.KejaPay.enums.InvoiceStatus;
import com.KejaPay.enums.Role;
import com.KejaPay.enums.RoomType;
import com.KejaPay.enums.UnitStatus;
import com.KejaPay.model.Invoice;
import com.KejaPay.model.LandlordNotification;
import com.KejaPay.model.Unit;
import com.KejaPay.model.User;
import com.KejaPay.repository.InvoiceRepository;
import com.KejaPay.repository.LandlordNotificationRepository;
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
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class UnitServiceImpl implements UnitService {

    private final UnitRepository unitRepository;
    private final UserRepository userRepository;
    private final InvoiceRepository invoiceRepository;
    private final LandlordNotificationRepository notificationRepository;

    public UnitServiceImpl(UnitRepository unitRepository, UserRepository userRepository, InvoiceRepository invoiceRepository,LandlordNotificationRepository notificationRepository){
        this.unitRepository = unitRepository;
        this.userRepository = userRepository;
        this.invoiceRepository = invoiceRepository;
        this.notificationRepository = notificationRepository;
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
            throw new ApiException(HttpStatus.CONFLICT, "ERR_UNIT_EXISTS", "Room already exists in the property");
        }
        Unit unit = Unit.builder()
                .unitNumber(createUnit.unitNumber().trim())
                .propertyName(createUnit.propertyName().trim())
                .location(createUnit.location() != null && !createUnit.location().isBlank()
                        ? createUnit.location().trim()
                        : "Murang'a")
                .description(createUnit.description() != null && !createUnit.description().isBlank()
                        ? createUnit.description().trim()
                        : null)
                .monthlyRent(createUnit.monthlyRent())
                .roomType(createUnit.roomType()!=null?createUnit.roomType(): RoomType.BEDSITTER)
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

        List<Unit> vacantUnits = unitRepository.findByUnitStatus(UnitStatus.VACANT);
        return vacantUnits.stream()
                .map(unit -> mapToResponse(unit, false))
                .toList();
    }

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

    @Override
    @PreAuthorize("hasRole('TENANT')")
    @Transactional(readOnly = true)
    public List<UnitResponse> getMyUnits() {
        User tenant = getCurrentUser();
        return unitRepository.findByTenantId(tenant.getId()).stream()
                .map(unit -> mapToResponse(unit, true))
                .toList();
    }

    @Override
    @PreAuthorize("hasRole('LANDLORD')")
    @Transactional
    public UnitResponse updateUnit(Long unitId, CreateUnit updateRequest) {
        User landlord = getCurrentUser();
        Unit unit = getOwnedUnit(unitId, landlord);

        unit.setUnitNumber(updateRequest.unitNumber().trim());
        unit.setPropertyName(updateRequest.propertyName().trim());
        if (updateRequest.location() != null && !updateRequest.location().isBlank()) {
            unit.setLocation(updateRequest.location().trim());
        }
        unit.setDescription(updateRequest.description() != null && !updateRequest.description().isBlank()
                ? updateRequest.description().trim()
                : null);
        unit.setMonthlyRent(updateRequest.monthlyRent());

        return mapToResponse(unitRepository.save(unit), true);
    }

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

    @Override
    @Transactional(readOnly = true)
    public List<UnitResponse> getPublicVacantUnits() {
        return unitRepository.findByUnitStatus(UnitStatus.VACANT).stream()
                .map(unit -> new UnitResponse(
                        unit.getId(),
                        unit.getUnitNumber(),
                        unit.getPropertyName(),
                        unit.getLocation(),
                        unit.getDescription(),
                        unit.getMonthlyRent(),
                        unit.getRoomType(),
                        unit.getPhotoUrl(),
                        unit.getUnitStatus(),
                        unit.getLandlord().getFullName(),
                        null,
                        null,
                        null
                ))
                .toList();
    }

    @Override
    @PreAuthorize("hasRole('LANDLORD')")
    @Transactional
    public UnitResponse uploadUnitPhoto(Long unitId, MultipartFile file) {
        User landlord = getCurrentUser();
        Unit unit = getOwnedUnit(unitId, landlord);

        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_EMPTY_FILE", "Please select an image file to upload");
        }
        String contentType = file.getContentType();
        if (contentType == null || !List.of("image/jpeg", "image/png", "image/webp").contains(contentType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_INVALID_IMAGE", "Only JPG, PNG, or WebP images are allowed");
        }

        try {
            Path uploadDir = Paths.get("uploads", "units");
            Files.createDirectories(uploadDir);

            String ext = contentType.equals("image/png") ? ".png" : contentType.equals("image/webp") ? ".webp" : ".jpg";
            String filename = "unit-" + unit.getId() + "-" + UUID.randomUUID().toString().substring(0, 8) + ext;
            Path targetPath = uploadDir.resolve(filename);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            unit.setPhotoUrl("/uploads/units/" + filename);
            return mapToResponse(unitRepository.save(unit), true);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "ERR_UPLOAD_FAILED", "Failed to save unit photo");
        }
    }

    @Override
    @PreAuthorize("hasRole('TENANT')")
    @Transactional
    public UnitResponse bookUnit(Long unitId) {
        User tenant = getCurrentUser();
        Unit unit = unitRepository.findById(unitId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ERR_UNIT_NOT_FOUND", "Unit not found"));

        UnitResponse booked = completeAssignment(unit, tenant);

        LocalDate todayNairobi = LocalDate.now(ZoneId.of("Africa/Nairobi"));
        String billingMonth = todayNairobi.format(DateTimeFormatter.ofPattern("yyyy-MM"));
        if (!invoiceRepository.existsByUnitIdAndBillingMonth(unit.getId(), billingMonth)) {
            String sanitizedUnit = unit.getUnitNumber().trim().replaceAll("\\s+", "-").toUpperCase();
            String invoiceNumber = "INV-" + billingMonth + "-" + sanitizedUnit + "-" + unit.getId();
            invoiceRepository.save(Invoice.builder()
                    .invoiceNumber(invoiceNumber)
                    .billingMonth(billingMonth)
                    .amountDue(unit.getMonthlyRent())
                    .dueDate(todayNairobi.plusDays(3))
                    .invoiceStatus(InvoiceStatus.UNPAID)
                    .unit(unit)
                    .user(tenant)
                    .build());
        }

        String alertMsg = String.format(
                "%s (%s · %s) booked Unit %s at %s (%s).",
                tenant.getFullName(),
                tenant.getPhoneNumber(),
                tenant.getEmailAddress(),
                unit.getUnitNumber(),
                unit.getPropertyName(),
                unit.getLocation()
        );
        notificationRepository.save(LandlordNotification.builder()
                .landlord(unit.getLandlord())
                .message(alertMsg)
                .build());

        return booked;
    }

    @Override
    @PreAuthorize("hasRole('LANDLORD')")
    @Transactional(readOnly = true)
    public List<NotificationResponse> getLandlordNotifications() {
        User landlord = getCurrentUser();
        return notificationRepository.findTop20ByLandlordIdOrderByCreatedAtDesc(landlord.getId()).stream()
                .map(n -> new NotificationResponse(n.getId(), n.getMessage(), n.isRead(), n.getCreatedAt()))
                .toList();
    }

    @Override
    @PreAuthorize("hasRole('LANDLORD')")
    @Transactional
    public void markNotificationsRead() {
        User landlord = getCurrentUser();
        List<LandlordNotification> list = notificationRepository.findTop20ByLandlordIdOrderByCreatedAtDesc(landlord.getId());
        list.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(list);
    }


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
                unit.getLocation(),
                unit.getDescription(),
                unit.getMonthlyRent(),
                unit.getRoomType(),
                unit.getPhotoUrl(),
                unit.getUnitStatus(),
                unit.getLandlord().getFullName(),
                unit.getLandlord().getPhoneNumber(),
                showTenant ? unit.getTenant().getFullName() : null,
                showTenant ? unit.getTenant().getPhoneNumber() : null
        );
    }
}
