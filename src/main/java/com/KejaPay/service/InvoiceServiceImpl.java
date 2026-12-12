package com.KejaPay.service;

import com.KejaPay.dto.request.GenerateInvoicesRequest;
import com.KejaPay.dto.response.InvoiceResponse;
import com.KejaPay.dto.response.InvoiceSummaryResponse;
import com.KejaPay.dto.response.ReceiptResponse;
import com.KejaPay.enums.InvoiceStatus;
import com.KejaPay.enums.Role;
import com.KejaPay.enums.UnitStatus;
import com.KejaPay.model.Invoice;
import com.KejaPay.model.Unit;
import com.KejaPay.model.User;
import com.KejaPay.repository.InvoiceRepository;
import com.KejaPay.repository.UnitRepository;
import com.walter.toolkit.security_starter.exception.ApiException;
import com.walter.toolkit.security_starter.user.CustomUserDetails;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;


@Service
public class InvoiceServiceImpl implements InvoiceService {

    private static final ZoneId NAIROBI_ZONE = ZoneId.of("Africa/Nairobi");

    private final InvoiceRepository invoiceRepository;
    private final UnitRepository unitRepository;


    public InvoiceServiceImpl(InvoiceRepository invoiceRepository, UnitRepository unitRepository) {
        this.invoiceRepository = invoiceRepository;
        this.unitRepository = unitRepository;
    }

    @Override
    @PreAuthorize("hasRole('LANDLORD')")
    @Transactional
    public List<InvoiceResponse> generateMonthlyInvoices(GenerateInvoicesRequest request) {
        User landlord = getCurrentUser();
        List<Unit> occupiedUnits = unitRepository.findByLandlordIdAndUnitStatus(landlord.getId(), UnitStatus.OCCUPIED);
        if (occupiedUnits.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_NO_OCCUPIED_UNITS", "You have no occupied units to generate invoices for");
        }

        // <--- CLEANED: Stray instruction comment removed
        InvoiceStatus initialStatus = request.dueDate().isBefore(LocalDate.now(NAIROBI_ZONE))
                ? InvoiceStatus.OVERDUE
                : InvoiceStatus.UNPAID;

        List<Invoice> newInvoices = new ArrayList<>();
        for (Unit unit : occupiedUnits) {
            if (unit.getTenant() == null) {
                continue;
            }
            boolean alreadyBilled = invoiceRepository.existsByUnitIdAndBillingMonth(unit.getId(), request.billingMonth());
            if (alreadyBilled) {
                continue;
            }
            String sanitizedUnit = unit.getUnitNumber().trim().replaceAll("\\s+", "-").toUpperCase();
            String invoiceNumber = "INV-" + request.billingMonth() + "-" + sanitizedUnit + "-" + unit.getId();

            Invoice invoice = Invoice.builder()
                    .invoiceNumber(invoiceNumber)
                    .billingMonth(request.billingMonth())
                    .amountDue(unit.getMonthlyRent())
                    .dueDate(request.dueDate())
                    .invoiceStatus(initialStatus)
                    .unit(unit)
                    .user(unit.getTenant())
                    .build();

            newInvoices.add(invoice);
        }

        if (newInvoices.isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_INVOICES_ALREADY_GENERATED", "All occupied units have already been billed for " + request.billingMonth());
        }

        try {
            return invoiceRepository.saveAll(newInvoices)
                    .stream()
                    .map(this::mapToResponse)
                    .toList();
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "ERR_INVOICES_ALREADY_GENERATED", "Invoices for " + request.billingMonth() + " were already generated");
        }
    }

    @Override
    @PreAuthorize("hasAnyRole('LANDLORD','TENANT')")
    @Transactional(readOnly = true)
    public List<InvoiceResponse> getInvoices(InvoiceStatus status, String billingMonth) {
        User currentUser = getCurrentUser();
        boolean hasMonth = billingMonth != null && !billingMonth.isBlank();
        List<Invoice> invoices;

        if (currentUser.getRole() == Role.LANDLORD) {
            if (status != null && hasMonth) {
                invoices = invoiceRepository.findByUnitLandlordIdAndInvoiceStatusAndBillingMonthOrderByDueDateDesc(currentUser.getId(), status, billingMonth.trim());
            } else if (status != null) {
                invoices = invoiceRepository.findByUnitLandlordIdAndInvoiceStatusOrderByDueDateDesc(currentUser.getId(), status);
            } else if (hasMonth) {
                invoices = invoiceRepository.findByUnitLandlordIdAndBillingMonthOrderByDueDateDesc(currentUser.getId(), billingMonth.trim());
            } else {
                invoices = invoiceRepository.findByUnitLandlordIdOrderByDueDateDesc(currentUser.getId());
            }
        } else {
            if (status != null && hasMonth) {
                invoices = invoiceRepository.findByUserIdAndInvoiceStatusAndBillingMonthOrderByDueDateDesc(currentUser.getId(), status, billingMonth.trim());
            } else if (status != null) {
                invoices = invoiceRepository.findByUserIdAndInvoiceStatusOrderByDueDateDesc(currentUser.getId(), status);
            } else if (hasMonth) {
                invoices = invoiceRepository.findByUserIdAndBillingMonthOrderByDueDateDesc(currentUser.getId(), billingMonth.trim());
            } else {
                invoices = invoiceRepository.findByUserIdOrderByDueDateDesc(currentUser.getId());
            }
        }
        return invoices.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @PreAuthorize("hasAnyRole('LANDLORD','TENANT')")
    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceById(Long invoiceId) {
        User currentUser = getCurrentUser();
        Invoice invoice = getAuthorizedInvoice(invoiceId, currentUser);
        return mapToResponse(invoice);
    }

    @Override
    @PreAuthorize("hasAnyRole('LANDLORD', 'TENANT')")
    @Transactional(readOnly = true)
    public ReceiptResponse getReceipt(Long invoiceId) {
        User currentUser = getCurrentUser();
        Invoice invoice = getAuthorizedInvoice(invoiceId, currentUser);

        if (invoice.getInvoiceStatus() != InvoiceStatus.PAID) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ERR_INVOICE_NOT_PAID", "Receipt is only available for paid invoices");
        }

        // <--- CHANGED: Clean null + confirmedViaQuery flag instead of magic "CONFIRMED-VIA-QUERY" string
        String mpesaReceipt = (invoice.getMpesaReceiptNumber() != null && !invoice.getMpesaReceiptNumber().isBlank())
                ? invoice.getMpesaReceiptNumber()
                : null;
        boolean confirmedViaQuery = (mpesaReceipt == null);

        return new ReceiptResponse(
                mpesaReceipt,
                confirmedViaQuery, // <--- ADDED
                invoice.getInvoiceNumber(),
                invoice.getBillingMonth(),
                invoice.getUnit().getPropertyName(),
                invoice.getUnit().getUnitNumber(),
                invoice.getUser().getFullName(),
                invoice.getUser().getPhoneNumber(),
                invoice.getAmountDue(),
                "KES",
                invoice.getPaidAt()
        );
    }

    @Override
    @PreAuthorize("hasRole('LANDLORD')")
    @Transactional(readOnly = true)
    public InvoiceSummaryResponse getLandlordSummary() {
        User landlord = getCurrentUser();
        List<Invoice> all = invoiceRepository.findByUnitLandlordIdOrderByDueDateDesc(landlord.getId());

        BigDecimal collected = BigDecimal.ZERO;
        BigDecimal outstanding = BigDecimal.ZERO;
        BigDecimal overdue = BigDecimal.ZERO;
        long paidCount = 0;
        long unpaidCount = 0;
        long overdueCount = 0;

        for (Invoice inv : all) {
            if (inv.getInvoiceStatus() == InvoiceStatus.PAID) {
                collected = collected.add(inv.getAmountDue());
                paidCount++;
            } else if (inv.getInvoiceStatus() == InvoiceStatus.OVERDUE) {
                overdue = overdue.add(inv.getAmountDue());
                outstanding = outstanding.add(inv.getAmountDue());
                overdueCount++;
            } else {
                outstanding = outstanding.add(inv.getAmountDue());
                unpaidCount++;
            }
        }
        return new InvoiceSummaryResponse(collected, outstanding, overdue, paidCount, unpaidCount, overdueCount);
    }

    // <--- CLEANED: Stray instruction comment removed
    @Scheduled(cron = "0 5 0 * * *", zone = "Africa/Nairobi")
    @Transactional
    public void markOverdueInvoices() {
        List<Invoice> overdueInvoices = invoiceRepository.findByInvoiceStatusAndDueDateBefore(
                InvoiceStatus.UNPAID, LocalDate.now(NAIROBI_ZONE));

        if (!overdueInvoices.isEmpty()) {
            overdueInvoices.forEach(inv -> inv.setInvoiceStatus(InvoiceStatus.OVERDUE));
            invoiceRepository.saveAll(overdueInvoices);
        }
    }

    private Invoice getAuthorizedInvoice(Long invoiceId, User currentUser) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ERR_INVOICE_NOT_FOUND", "Invoice not found"));

        boolean isTenantOwner = invoice.getUser() != null && invoice.getUser().getId().equals(currentUser.getId());
        boolean isLandlordOwner = invoice.getUnit().getLandlord().getId().equals(currentUser.getId());
        if (!isTenantOwner && !isLandlordOwner) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ERR_ACCESS_DENIED", "You do not have permission to access this invoice");
        }
        return invoice;
    }
    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails principal)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "ERR_UNAUTHENTICATED", "Authentication required");
        }
        return (User) principal.user();
    }
    private InvoiceResponse mapToResponse(Invoice invoice) {
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getInvoiceNumber(),
                invoice.getBillingMonth(),
                invoice.getUnit().getUnitNumber(),
                invoice.getUnit().getPropertyName(),
                invoice.getUser().getFullName(),
                invoice.getAmountDue(),
                invoice.getDueDate(),
                invoice.getInvoiceStatus(),
                invoice.getPaidAt()
        );
    }
}