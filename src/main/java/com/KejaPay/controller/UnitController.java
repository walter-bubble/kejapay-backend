package com.KejaPay.controller;

import com.KejaPay.dto.request.AssignUnitRequest;
import com.KejaPay.dto.request.CreateUnit;
import com.KejaPay.dto.response.NotificationResponse;
import com.KejaPay.dto.response.UnitResponse;
import com.KejaPay.enums.UnitStatus;
import com.KejaPay.service.UnitService;
import com.walter.toolkit.security_starter.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/units")
public class UnitController {

    private final UnitService unitService;

    public UnitController(UnitService unitService){
        this.unitService=unitService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UnitResponse>>createVacancy(@Valid @RequestBody CreateUnit createUnit){
        UnitResponse response = unitService.createVacancy(createUnit);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Unit created Successfully",response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<UnitResponse>>>getAllUnits(@RequestParam(required = false)UnitStatus status){
        List<UnitResponse>units= unitService.getAllUnits(status);
        return ResponseEntity.ok(ApiResponse.success("All units fetched successfully",units));
    }

    @PutMapping("/{unitId}/assign/{tenantId}")
    public  ResponseEntity<ApiResponse<UnitResponse>>assignUnit(@PathVariable Long unitId,@PathVariable Long tenantId){
        UnitResponse response = unitService.assignUnits(unitId,tenantId);
        return ResponseEntity.ok(ApiResponse.success("Tenant assigned to the unit successfully",response));
    }

    @GetMapping("/my-unit")
    public ResponseEntity<ApiResponse<List<UnitResponse>>> getMyUnits() {
        return ResponseEntity.ok(ApiResponse.success("My unit fetched successfully", unitService.getMyUnits()));
    }

    @GetMapping("/{unitId}")
    public ResponseEntity<ApiResponse<UnitResponse>> getUnitById(@PathVariable Long unitId) {
        return ResponseEntity.ok(ApiResponse.success("Unit fetched successfully", unitService.getUnitById(unitId)));
    }

    @PutMapping("/{unitId}")
    public ResponseEntity<ApiResponse<UnitResponse>> updateUnit(
            @PathVariable Long unitId,
            @Valid @RequestBody CreateUnit updateRequest) {
        return ResponseEntity.ok(ApiResponse.success("Unit updated successfully", unitService.updateUnit(unitId, updateRequest)));
    }

    @DeleteMapping("/{unitId}")
    public ResponseEntity<ApiResponse<Void>> deleteUnit(@PathVariable Long unitId) {
        unitService.deleteUnit(unitId);
        return ResponseEntity.ok(ApiResponse.success("Unit deleted successfully", null));
    }

    @PutMapping("/{unitId}/assign")
    public ResponseEntity<ApiResponse<UnitResponse>> assignUnitByIdentifier(
            @PathVariable Long unitId,
            @Valid @RequestBody AssignUnitRequest request) {
        UnitResponse response = unitService.assignUnitByIdentifier(unitId, request);
        return ResponseEntity.ok(ApiResponse.success("Tenant assigned to unit successfully", response));
    }

    @PutMapping("/{unitId}/vacate")
    public ResponseEntity<ApiResponse<UnitResponse>> vacateUnit(@PathVariable Long unitId) {
        UnitResponse response = unitService.vacateUnit(unitId);
        return ResponseEntity.ok(ApiResponse.success("Unit vacated successfully", response));
    }

    @CrossOrigin(origins = "*")
    @GetMapping("/vacant")
    public ResponseEntity<ApiResponse<List<UnitResponse>>> getPublicVacantUnits() {
        return ResponseEntity.ok(ApiResponse.success("Vacant units fetched successfully", unitService.getPublicVacantUnits()));
    }

    @PostMapping(value = "/{unitId}/photo", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UnitResponse>> uploadUnitPhoto(
            @PathVariable Long unitId,
            @RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success("Unit photo uploaded successfully", unitService.uploadUnitPhoto(unitId, file)));
    }
    @PostMapping("/{unitId}/book")
    public ResponseEntity<ApiResponse<UnitResponse>> bookUnit(@PathVariable Long unitId) {
        return ResponseEntity.ok(ApiResponse.success("Unit booked successfully! Proceed to pay rent.", unitService.bookUnit(unitId)));
    }

    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getNotifications() {
        return ResponseEntity.ok(ApiResponse.success("Notifications fetched", unitService.getLandlordNotifications()));
    }

    @PutMapping("/notifications/read")
    public ResponseEntity<ApiResponse<Void>> markNotificationsRead() {
        unitService.markNotificationsRead();
        return ResponseEntity.ok(ApiResponse.success("Notifications marked read", null));
    }
}