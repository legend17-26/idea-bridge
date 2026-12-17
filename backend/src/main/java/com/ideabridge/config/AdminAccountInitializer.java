package com.ideabridge.config;

import com.ideabridge.service.AdminBootstrapService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Triggers controlled single-administrator provisioning at startup when enabled.
 */
@Component
public class AdminAccountInitializer implements ApplicationRunner {

    private final AdminBootstrapService adminBootstrapService;
    private final boolean bootstrapEnabled;
    private final String adminUsername;
    private final String adminEmail;
    private final String adminPassword;

    public AdminAccountInitializer(
            AdminBootstrapService adminBootstrapService,
            @Value("${app.admin.bootstrap-enabled:true}") boolean bootstrapEnabled,
            @Value("${app.admin.username:}") String adminUsername,
            @Value("${app.admin.email:}") String adminEmail,
            @Value("${app.admin.password:}") String adminPassword
    ) {
        this.adminBootstrapService = adminBootstrapService;
        this.bootstrapEnabled = bootstrapEnabled;
        this.adminUsername = adminUsername;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!bootstrapEnabled) {
            return;
        }
        adminBootstrapService.provisionDedicatedAdmin(adminUsername, adminEmail, adminPassword);
    }
}
