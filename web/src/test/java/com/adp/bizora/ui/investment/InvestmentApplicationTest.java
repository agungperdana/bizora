package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.application.InvestmentService;
import com.adp.bizora.investment.domain.InvestmentRequest;
import com.adp.bizora.investment.domain.UserAccountName;
import com.adp.bizora.security.application.UserRegistrationService;
import com.adp.bizora.security.domain.RoleName;
import com.adp.bizora.security.domain.RoleRepository;
import com.adp.bizora.security.domain.User;
import com.adp.bizora.security.domain.UserName;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.Optional;
import com.adp.bizora.security.domain.UserRepository;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import com.adp.bizora.shared.money.Money;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.concurrent.DelegatingSecurityContextExecutorService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.adp.bizora.security.domain.UserStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:investment_web;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=validate",
        "vaadin.launch-browser=false"
})
@org.springframework.security.test.context.support.WithMockUser(roles = {"INVESTMENT_VIEW_ALL",
        "INVESTMENT_CREATE", "INVESTMENT_WITHDRAW", "INVESTMENT_MANAGE_ACCOUNTS"})
class InvestmentApplicationTest {
    @Autowired
    InvestmentService service;
    @Autowired
    com.adp.bizora.investment.application.InvestmentRequestService requestService;
    @Autowired
    UserRepository users;
    @Autowired
    UserRegistrationService registration;
    @Autowired
    RoleRepository roles;
    @Autowired
    AuthenticationProvider authentication;
    @Autowired
    TransactionTemplate transactions;

    @Test
    void applicationLoadsSchemaAndCommitsInvestmentChanges() {
        Money opening = new Money(new BigDecimal("1000"), Currency.getInstance("IDR"));
        UUID id = service.create("INV-SARI", "Sari", "sari@example.com", "08123456789", opening, LocalDate.of(2026, 1, 1),
                BigDecimal.ZERO, java.util.List.of()).investmentId().value();
        service.withdraw(id, new Money(new BigDecimal("200"), opening.currency()));
        assertThat(service.investment(id).orElseThrow().investAmount())
                .isEqualTo(new Money(new BigDecimal("800"), opening.currency()));
    }

    @Test
    void aNewInvestmentRegistersItsEmailAsAUserInTheBackground() throws Exception {
        String email = "rina@example.com";
        Money opening = new Money(new BigDecimal("100"), Currency.getInstance("IDR"));
        var investment = service.create("INV-RINA", "Rina", email, "08123456789", opening, LocalDate.of(2026, 1, 1),
                BigDecimal.ZERO, List.of());

        assertThat(investment.userAccounts()).containsExactly(new UserAccountName(email));
        for (int i = 0; i < 100 && findUser(email).isEmpty(); i++) {
            Thread.sleep(100);
        }
        assertThat(authentication.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, email))
                .getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_INVESTOR")
                .noneMatch(authority -> authority.startsWith("ROLE_INVESTMENT"));

        assertThat(findUser(email).orElseThrow().roles()).containsExactly(
                transactions.execute(status -> roles.findByName(new RoleName("INVESTOR"))).orElseThrow().roleId());

        // Registering the same user again keeps the existing one.
        var userId = findUser(email).orElseThrow().userId();
        registration.registerIfMissing(email);
        assertThat(findUser(email).orElseThrow().userId()).isEqualTo(userId);
    }

    @Test
    @org.springframework.security.test.context.support.WithMockUser(roles = {"INVESTMENT_VIEW_ALL",
            "INVESTMENT_CREATE", "INVESTMENT_CLOSE", "INVESTMENT_UPDATE", "INVESTMENT_REMOVE"})
    void closingReopeningAndRemovingAnInvestmentFollowsThroughToItsInvestorAccount() throws Exception {
        String email = "tono@example.com";
        Money opening = new Money(new BigDecimal("100"), Currency.getInstance("IDR"));
        UUID id = service.create("INV-TONO", "Tono", email, "08123456789", opening, LocalDate.of(2026, 1, 1),
                BigDecimal.ZERO, List.of()).investmentId().value();
        await(() -> findUser(email).isPresent());
        assertThatThrownBy(() -> service.remove(id)).hasMessageContaining("Close the investment");

        service.close(id, opening);
        await(() -> findUser(email).orElseThrow().status() == UserStatus.DISABLED);

        service.reopen(id);
        await(() -> findUser(email).orElseThrow().status() == UserStatus.ACTIVE);
        assertThat(service.investment(id).orElseThrow().isClosed()).isFalse();

        service.close(id, new Money(BigDecimal.ZERO, opening.currency()));
        await(() -> findUser(email).orElseThrow().status() == UserStatus.DISABLED);
        service.remove(id);
        await(() -> findUser(email).isEmpty());
        assertThat(service.investment(id)).isEmpty();
    }

    @Test
    @org.springframework.security.test.context.support.WithMockUser(username = "wati@example.com",
            roles = {"INVESTMENT_CREATE", "INVESTMENT_REQUEST_MANAGE", "INVESTMENT_ADD_MONEY"})
    void approvingAnInvestorsRequestCarriesItOutOnce() {
        Money opening = new Money(new BigDecimal("100"), Currency.getInstance("IDR"));
        UUID id = service.create("INV-WATI", "Wati", "wati@example.com", "08123456789", opening,
                LocalDate.of(2026, 1, 1), BigDecimal.ZERO, List.of()).investmentId().value();
        Money fifty = new Money(new BigDecimal("50"), opening.currency());
        assertThatThrownBy(() -> requestService.submit(id, InvestmentRequest.Type.WITHDRAW,
                new Money(new BigDecimal("101"), opening.currency()))).hasMessageContaining("exceeds");
        requestService.submit(id, InvestmentRequest.Type.ADD_MONEY, fifty);
        assertThatThrownBy(() -> requestService.submit(id, InvestmentRequest.Type.ADD_MONEY, fifty))
                .hasMessageContaining("already waiting");
        requestService.submit(id, InvestmentRequest.Type.WITHDRAW, fifty);

        UUID add = pendingRequest(id, InvestmentRequest.Type.ADD_MONEY);
        requestService.approve(add);
        assertThatThrownBy(() -> requestService.approve(add)).hasMessageContaining("already decided");
        // Without the permission to withdraw, approving changes nothing.
        UUID withdrawal = pendingRequest(id, InvestmentRequest.Type.WITHDRAW);
        assertThatThrownBy(() -> requestService.approve(withdrawal))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        assertThat(requestService.pendingCount()).isEqualTo(1);
        requestService.reject(withdrawal, "Not this month");

        assertThat(service.myInvestments().getFirst().investAmount())
                .isEqualTo(new Money(new BigDecimal("150"), opening.currency()));
        assertThat(requestService.myRequests(id)).extracting(InvestmentRequest::status)
                .containsExactly(InvestmentRequest.Status.REJECTED, InvestmentRequest.Status.APPROVED);
    }

    @Test
    @org.springframework.security.test.context.support.WithMockUser(username = "joko@example.com",
            roles = {"INVESTMENT_CREATE", "INVESTMENT_REQUEST_MANAGE", "INVESTMENT_WITHDRAW"})
    void approvingAWithdrawalOfTheWholeBalanceClosesTheInvestment() throws Exception {
        String email = "joko@example.com";
        Money opening = new Money(new BigDecimal("100"), Currency.getInstance("IDR"));
        UUID id = service.create("INV-JOKO", "Joko", email, "08123456789", opening, LocalDate.of(2026, 1, 1),
                BigDecimal.ZERO, List.of()).investmentId().value();
        await(() -> findUser(email).isPresent());
        requestService.submit(id, InvestmentRequest.Type.WITHDRAW, opening);
        requestService.approve(pendingRequest(id, InvestmentRequest.Type.WITHDRAW));

        assertThat(service.myInvestments().getFirst().isClosed()).isTrue();
        await(() -> findUser(email).orElseThrow().status() == UserStatus.DISABLED);
    }

    private UUID pendingRequest(UUID investmentId, InvestmentRequest.Type type) {
        return requestService.myRequests(investmentId).stream()
                .filter(request -> request.type() == type && request.status() == InvestmentRequest.Status.PENDING)
                .findFirst().orElseThrow().id();
    }

    private static void await(java.util.function.BooleanSupplier condition) throws InterruptedException {
        for (int i = 0; i < 100 && !condition.getAsBoolean(); i++) {
            Thread.sleep(100);
        }
        assertThat(condition.getAsBoolean()).isTrue();
    }

    private Optional<User> findUser(String userName) {
        return transactions.execute(status -> users.findByUserName(new UserName(userName)));
    }

    @Test
    @org.springframework.security.test.context.support.WithMockUser(username = "dewi@example.com", roles = {})
    void theSignedInAccountSeesItsInvestmentWithoutAnyPermission() {
        assertThat(service.myInvestments()).isEmpty();
    }

    @Test
    void concurrentWithdrawalsCannotOverdraw() throws Exception {
        Money opening = new Money(new BigDecimal("100"), Currency.getInstance("IDR"));
        UUID id = service.create("INV-BUDI", "Budi", "budi@example.com", "08123456789", opening, LocalDate.of(2026, 1, 1),
                BigDecimal.ZERO, java.util.List.of()).investmentId().value();
        Money withdrawal = new Money(new BigDecimal("80"), opening.currency());
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = new DelegatingSecurityContextExecutorService(Executors.newFixedThreadPool(2))) {
            Callable<Boolean> task = () -> {
                start.await();
                try {
                    service.withdraw(id, withdrawal);
                    return true;
                } catch (IllegalArgumentException e) {
                    return false;
                }
            };
            Future<Boolean> first = executor.submit(task);
            Future<Boolean> second = executor.submit(task);
            start.countDown();
            assertThat(List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(true, false);
        }
        assertThat(service.investment(id).orElseThrow().investAmount())
                .isEqualTo(new Money(new BigDecimal("20"), opening.currency()));
    }

    @Test
    void concurrentAccountLinksCannotExceedTheLimit() throws Exception {
        Money opening = new Money(new BigDecimal("100"), Currency.getInstance("IDR"));
        UUID id = service.create("INV-MAYA", "Maya", "maya@example.com", "08123456789", opening, LocalDate.of(2026, 1, 1),
                BigDecimal.ZERO, java.util.List.of()).investmentId().value();
        service.linkAccount(id, "first");
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = new DelegatingSecurityContextExecutorService(Executors.newFixedThreadPool(2))) {
            Future<Boolean> first = executor.submit(() -> linkAccountAfter(start, id, "third"));
            Future<Boolean> second = executor.submit(() -> linkAccountAfter(start, id, "fourth"));
            start.countDown();
            assertThat(List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(true, false);
        }
        assertThat(service.investment(id).orElseThrow().userAccounts()).hasSize(3);
    }

    private boolean linkAccountAfter(CountDownLatch start, UUID id, String name) throws InterruptedException {
        start.await();
        try {
            service.linkAccount(id, name);
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }
}
