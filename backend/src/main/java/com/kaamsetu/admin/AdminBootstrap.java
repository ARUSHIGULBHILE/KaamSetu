package com.kaamsetu.admin;

import com.kaamsetu.user.Role;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

// Creates the single initial ADMIN account on startup from environment variables if none exists yet.
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminPhone;
    private final String adminPassword;

    public AdminBootstrap(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.phone:}") String adminPhone,
            @Value("${app.admin.password:}") String adminPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminPhone = adminPhone;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminPhone == null || adminPhone.isBlank()
                || adminPassword == null || adminPassword.isBlank()) {
            log.info("Admin bootstrap skipped: ADMIN_PHONE or ADMIN_PASSWORD is not configured");
            return;
        }

        // Only one initial admin is bootstrapped; admins are never created via public API.
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }

        String normalizedPhone = adminPhone.trim();
        if (userRepository.existsByPhone(normalizedPhone)) {
            log.warn("Admin bootstrap skipped: configured ADMIN_PHONE is already registered");
            return;
        }

        User admin = new User();
        admin.setName("KaamSetu Admin");
        admin.setPhone(normalizedPhone);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        admin.setDistrict("Pune");
        admin.setTaluka("Pune City");
        admin.setVillage("Pune");
        admin.setAvailable(false);
        admin.setPreferredLanguage("en");
        admin.setBlocked(false);
        admin.setTest(false);
        admin.setMustChangePassword(true);
        admin.setAgeConfirmed(true);
        admin.setConsentVersion("v1");
        admin.setConsentAcceptedAt(LocalDateTime.now());

        userRepository.save(admin);
        log.info("Admin bootstrap created initial ADMIN account");
    }
}
