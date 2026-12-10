package com.kaamsetu.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

// Database access for User accounts.
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByPhone(String phone);

    boolean existsByPhone(String phone);

    boolean existsByRole(Role role);

    long countByRoleAndIsTestFalseAndDeletedAtIsNull(Role role);

    @Query("""
            SELECT u FROM User u
             WHERE u.deletedAt IS NULL
               AND (:role IS NULL OR u.role = :role)
               AND (:blocked IS NULL OR u.isBlocked = :blocked)
               AND (:q IS NULL
                    OR LOWER(u.name) LIKE LOWER(CONCAT('%', :q, '%'))
                    OR u.phone LIKE CONCAT('%', :q, '%'))
            """)
    Page<User> searchAdminUsers(
            @Param("role") Role role,
            @Param("blocked") Boolean blocked,
            @Param("q") String q,
            Pageable pageable);
}
