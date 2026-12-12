package com.KejaPay.repository;

import com.KejaPay.enums.InvoiceStatus;
import com.KejaPay.model.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice,Long> {
    boolean existsByUnitId(Long unitId); // <--- ADDED: Used by UnitService before deleting a unit
    boolean existsByUnitIdAndBillingMonth(Long unitId, String billingMonth);

    List<Invoice> findByUnitLandlordIdOrderByDueDateDesc(Long landlordId);
    List<Invoice> findByUnitLandlordIdAndInvoiceStatusOrderByDueDateDesc(Long landlordId, InvoiceStatus status);
    List<Invoice> findByUnitLandlordIdAndBillingMonthOrderByDueDateDesc(Long landlordId, String billingMonth); // <--- ADDED
    List<Invoice> findByUnitLandlordIdAndInvoiceStatusAndBillingMonthOrderByDueDateDesc(Long landlordId, InvoiceStatus status, String billingMonth); // <--- ADDED

    // <--- CHANGED: Query via invoice.user (historical tenant) instead of unit.tenant so vacated tenants keep their history
    List<Invoice> findByUserIdOrderByDueDateDesc(Long tenantId);
    List<Invoice> findByUserIdAndInvoiceStatusOrderByDueDateDesc(Long tenantId, InvoiceStatus status);
    List<Invoice> findByUserIdAndBillingMonthOrderByDueDateDesc(Long tenantId, String billingMonth); // <--- ADDED
    List<Invoice> findByUserIdAndInvoiceStatusAndBillingMonthOrderByDueDateDesc(Long tenantId, InvoiceStatus status, String billingMonth); // <--- ADDED

    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);
    List<Invoice> findByInvoiceStatusAndDueDateBefore(InvoiceStatus invoiceStatus, LocalDate date);



}
