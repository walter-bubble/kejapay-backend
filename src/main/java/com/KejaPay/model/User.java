package com.KejaPay.model;

import com.KejaPay.enums.Role;
import com.walter.toolkit.security_starter.user.SecurityUser;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "users",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_users_email_address", columnNames = "email_address")
        }
)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class User implements SecurityUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false,length = 50)
    private String fullName;

    @Column(nullable = false,unique = true,length = 20)
    private String nationalId;

    @Column(nullable = false,unique = true,length = 15)
    private String phoneNumber;

    @Column(nullable = false,length = 120)
    private String emailAddress;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false)
    private String password;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @Override
    public String getEmailAddress(){
        return this.emailAddress;
    }

    @Override
    public List<String> getRoles() {
        return List.of(this.role.name());
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}