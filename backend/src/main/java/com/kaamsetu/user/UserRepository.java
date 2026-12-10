package com.kaamsetu.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

// Database access for User accounts.
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByPhone(String phone);

    boolean existsByPhone(String phone);

    boolean existsByRole(Role role);
}
