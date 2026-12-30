package com.adp.bizora.config;

import com.adp.bizora.security.application.FirstAdministratorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
class FirstAdministratorSetup implements ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(FirstAdministratorSetup.class);

    private final FirstAdministratorService service;
    private final AdminProperties admin;

    FirstAdministratorSetup(FirstAdministratorService service, AdminProperties admin) {
        this.service = service;
        this.admin = admin;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (service.administratorExists()) {
            return;
        }
        if (isBlank(admin.username()) || isBlank(admin.password())) {
            LOG.warn("No administrator exists, so nobody can sign in. Set BIZORA_ADMIN_USERNAME and "
                    + "BIZORA_ADMIN_PASSWORD and restart Bizora.");
            return;
        }
        service.create(admin.username(), admin.password());
        LOG.info("Created the first administrator.");
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
