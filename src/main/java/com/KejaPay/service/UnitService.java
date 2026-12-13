package com.KejaPay.service;

import com.KejaPay.dto.request.AssignUnitRequest;
import com.KejaPay.dto.request.CreateUnit;
import com.KejaPay.dto.response.NotificationResponse;
import com.KejaPay.dto.response.UnitResponse;
import com.KejaPay.enums.UnitStatus;

import java.util.List;

public interface UnitService {
    List<UnitResponse> getAllUnits(UnitStatus status);
    UnitResponse createVacancy(CreateUnit createUnit);
    UnitResponse assignUnits(Long unitId, Long tenantId);
    UnitResponse getUnitById(Long unitId);
    List<UnitResponse> getMyUnits();
    UnitResponse updateUnit(Long unitId, CreateUnit updateRequest);
    void deleteUnit(Long unitId);
    UnitResponse assignUnitByIdentifier(Long unitId, AssignUnitRequest request);
    UnitResponse vacateUnit(Long unitId);
    List<UnitResponse> getPublicVacantUnits();
    UnitResponse uploadUnitPhoto(Long unitId, org.springframework.web.multipart.MultipartFile file);
    UnitResponse bookUnit(Long unitId);
    List<NotificationResponse> getLandlordNotifications();
    void markNotificationsRead();
}
