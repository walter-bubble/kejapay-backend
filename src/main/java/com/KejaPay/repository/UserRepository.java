package com.KejaPay.repository;

import com.KejaPay.enums.Role;
import com.KejaPay.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User,Long> {
    boolean existsByEmailAddress(String emailAddress);
    boolean existsByPhoneNumber(String phoneNumber);
    boolean existsByNationalId(String nationalId);
    Optional<User> findByEmailAddress(String emailAddress);
    List<User> findByRoleOrderByFullNameAsc(Role role);

    @Query("""
            SELECT u FROM User u
            WHERE u.role = :role
              AND (LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(u.emailAddress) LIKE LOWER(CONCAT('%', :search, '%'))
                OR u.phoneNumber LIKE CONCAT('%', :search, '%'))
            ORDER BY u.fullName ASC
            """)
    List<User> searchUsersByRole(@Param("role") Role role, @Param("search") String search);
    Optional<User> findByEmailAddressOrPhoneNumber(String emailAddress, String phoneNumber);


}
