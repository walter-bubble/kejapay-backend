package com.KejaPay.controller;

import com.KejaPay.dto.request.AssignUnitRequest;
import com.KejaPay.dto.request.CreateUnit;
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
    // <--- ADDED: Tenant's current assigned unit(s)
    @GetMapping("/my-unit")
    public ResponseEntity<ApiResponse<List<UnitResponse>>> getMyUnits() {
        return ResponseEntity.ok(ApiResponse.success("My unit fetched successfully", unitService.getMyUnits()));
    }

    // <--- ADDED: Single unit details
    @GetMapping("/{unitId}")
    public ResponseEntity<ApiResponse<UnitResponse>> getUnitById(@PathVariable Long unitId) {
        return ResponseEntity.ok(ApiResponse.success("Unit fetched successfully", unitService.getUnitById(unitId)));
    }

    // <--- ADDED: Update unit details
    @PutMapping("/{unitId}")
    public ResponseEntity<ApiResponse<UnitResponse>> updateUnit(
            @PathVariable Long unitId,
            @Valid @RequestBody CreateUnit updateRequest) {
        return ResponseEntity.ok(ApiResponse.success("Unit updated successfully", unitService.updateUnit(unitId, updateRequest)));
    }

    // <--- ADDED: Delete vacant unit with no invoices
    @DeleteMapping("/{unitId}")
    public ResponseEntity<ApiResponse<Void>> deleteUnit(@PathVariable Long unitId) {
        unitService.deleteUnit(unitId);
        return ResponseEntity.ok(ApiResponse.success("Unit deleted successfully", null));
    }
    // <--- ADDED: Assign tenant by email or phone number
    @PutMapping("/{unitId}/assign")
    public ResponseEntity<ApiResponse<UnitResponse>> assignUnitByIdentifier(
            @PathVariable Long unitId,
            @Valid @RequestBody AssignUnitRequest request) {
        UnitResponse response = unitService.assignUnitByIdentifier(unitId, request);
        return ResponseEntity.ok(ApiResponse.success("Tenant assigned to unit successfully", response));
    }

    // <--- ADDED: Vacate/unassign tenant from unit
    @PutMapping("/{unitId}/vacate")
    public ResponseEntity<ApiResponse<UnitResponse>> vacateUnit(@PathVariable Long unitId) {
        UnitResponse response = unitService.vacateUnit(unitId);
        return ResponseEntity.ok(ApiResponse.success("Unit vacated successfully", response));
    }
}