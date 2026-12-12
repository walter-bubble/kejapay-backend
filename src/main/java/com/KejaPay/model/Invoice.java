package com.KejaPay.model;

import com.KejaPay.enums.InvoiceStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name="invoices",uniqueConstraints = @UniqueConstraint(columnNames = {"unit_id","billing_month"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Invoice {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="unit_id",nullable = false)
    private Unit unit;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="tenant_id",nullable = false)
    private User user;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false,unique = true)
    private String invoiceNumber;

    @Column(nullable = false,length = 7)
    private String billingMonth;

    @Column(nullable = false,precision = 10,scale=2)
    private BigDecimal amountDue;

    @Column(nullable = false)
    private LocalDate dueDate;

    private String mpesaReceiptNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InvoiceStatus invoiceStatus;

    private LocalDateTime paidAt;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}