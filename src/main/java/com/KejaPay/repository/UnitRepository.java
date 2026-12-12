package com.KejaPay.repository;

import com.KejaPay.enums.UnitStatus;
import com.KejaPay.model.Unit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UnitRepository extends JpaRepository<Unit,Long> {
    List<Unit> findByLandlordId(Long landlordId);
    List<Unit> findByLandlordIdAndUnitStatus(Long landlordId, UnitStatus status);
    List<Unit> findByUnitStatus(UnitStatus status);
    boolean existsByLandlordIdAndPropertyNameAndUnitNumber(Long landlordId, String propertyName, String unitNumber);
    List<Unit> findByTenantId(Long tenantId);
    boolean existsByTenantId(Long tenantId);



}
