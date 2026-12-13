package com.KejaPay.model;

import com.KejaPay.enums.RoomType;
import com.KejaPay.enums.UnitStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "units_rooms",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_landlord_property_unit",
                        columnNames = {"landlord_id", "property_name", "unit_number"}
                )})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Unit {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="landlord_id",nullable = false)
    private User landlord;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="tenant_id")
    private User tenant;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String unitNumber;

    @Column(nullable = false)
    private String propertyName;

    @Column(nullable = false,precision = 10,scale = 2)
    private BigDecimal monthlyRent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UnitStatus unitStatus;

    @Column(nullable = false,length = 150)
    private String location;

    @Column(length = 2500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RoomType roomType;

    @Column(length = 500)
    private String photoUrl;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}