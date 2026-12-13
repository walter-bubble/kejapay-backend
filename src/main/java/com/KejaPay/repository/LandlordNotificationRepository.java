package com.KejaPay.repository;

import com.KejaPay.model.LandlordNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LandlordNotificationRepository extends JpaRepository<LandlordNotification,Long> {
    List<LandlordNotification> findTop20ByLandlordIdOrderByCreatedAtDesc(Long landlordId);
}
