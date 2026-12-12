package com.KejaPay.repository;

import com.KejaPay.model.InvoicePaymentAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InvoicePaymentAttemptRepository extends JpaRepository<InvoicePaymentAttempt, Long> {
    Optional<InvoicePaymentAttempt> findByReferenceId(String referenceId);
    List<InvoicePaymentAttempt> findByInvoiceIdOrderByCreatedAtDesc(Long invoiceId);
}
