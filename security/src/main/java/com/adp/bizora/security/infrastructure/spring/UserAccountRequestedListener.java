package com.adp.bizora.security.infrastructure.spring;

import com.adp.bizora.security.application.UserRegistrationService;
import com.adp.bizora.shared.event.UserAccountRequested;
import com.adp.bizora.shared.event.UserAccountStateRequested;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Runs on another thread, only after the publisher's transaction commits. A failure is logged and
 * does not affect the publisher; events still pending when the application stops are lost.
 */
@Component
@EnableAsync
class UserAccountRequestedListener {
    private final UserRegistrationService registration;

    UserAccountRequestedListener(UserRegistrationService registration) {
        this.registration = registration;
    }

    @Async
    @TransactionalEventListener
    public void on(UserAccountRequested event) {
        registration.registerIfMissing(event.userName());
    }

    @Async
    @TransactionalEventListener
    public void on(UserAccountStateRequested event) {
        switch (event.state()) {
            case DISABLED -> registration.disableInvestors(event.userNames());
            case ENABLED -> registration.enableInvestors(event.userNames());
            case REMOVED -> registration.removeInvestors(event.userNames());
        }
    }
}
