package com.kuleshov.authservice.config;

import com.kuleshov.authservice.entity.AuthUser;
import com.kuleshov.authservice.entity.Role;
import com.kuleshov.authservice.repository.AuthUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final AuthUserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final String adminLogin;
    private final String adminPassword;

    public AdminInitializer(AuthUserRepository repository,
                            PasswordEncoder passwordEncoder,
                            @Value("${ADMIN_LOGIN:}") String adminLogin,
                            @Value("${ADMIN_PASSWORD:}") String adminPassword) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.adminLogin = adminLogin;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminLogin.isBlank() || adminPassword.isBlank()) {
            log.info("Admin bootstrap skipped: ADMIN_LOGIN / ADMIN_PASSWORD not set");
            return;
        }

        if (repository.existsByLogin(adminLogin)) {
            log.info("Admin '{}' already exists, skipping bootstrap", adminLogin);
            return;
        }

        AuthUser admin = new AuthUser(adminLogin, passwordEncoder.encode(adminPassword), Role.ADMIN);
        repository.save(admin);
        log.info("Admin '{}' created with role ADMIN", adminLogin);
    }
}