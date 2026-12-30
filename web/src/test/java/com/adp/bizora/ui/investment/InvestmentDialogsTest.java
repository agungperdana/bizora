package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.domain.EmailAddress;
import com.adp.bizora.investment.domain.PhoneNumber;
import com.adp.bizora.investment.domain.InvestStart;
import com.adp.bizora.investment.domain.Investment;
import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.investment.domain.InvestorId;
import com.adp.bizora.investment.domain.InvestorName;
import com.adp.bizora.investment.domain.ProfitSharing;
import com.adp.bizora.investment.domain.UserAccountName;
import com.adp.bizora.investment.application.InvestmentService;
import com.adp.bizora.shared.money.Money;
import com.adp.bizora.ui.component.MoneyFormat;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.TextField;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Currency;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class InvestmentDialogsTest {
    private final InvestmentService service = mock(InvestmentService.class);
    private final com.adp.bizora.investment.application.InvestmentRequestService requests =
            mock(com.adp.bizora.investment.application.InvestmentRequestService.class);
    private final InvestmentDialogs dialogs = new InvestmentDialogs(service, new MoneyFormat("IDR", "Rp", "id-ID", 0),
            requests);
    private final AtomicInteger saved = new AtomicInteger();
    private final UI ui = new UI();

    @BeforeEach
    void setUp() {
        UI.setCurrent(ui);
    }

    @AfterEach
    void tearDown() {
        UI.setCurrent(null);
    }

    @Test
    void createsInvestmentWithEnteredAmount() {
        Set<UserAccountName> accounts = new LinkedHashSet<>();
        Dialog accountList = dialogs.pendingAccountsDialog(accounts, () -> { });
        field(accountList, "User account name").setValue("sari");
        contentButton(accountList, "Add account").click();
        Dialog dialog = dialogs.newInvestmentDialog(saved::incrementAndGet, accounts);
        field(dialog, "Investor ID").setValue("INV-001");
        field(dialog, "Investor name").setValue("Sari");
        field(dialog, "Email").setValue("sari@example.com");
        field(dialog, "Phone").setValue("08123456789");
        field(dialog, "Initial investment").setValue("1.000");
        button(dialog, "Save investment").click();

        verify(service).create(eq("INV-001"), eq("Sari"), eq("sari@example.com"), eq("08123456789"),
                eq(new Money(new BigDecimal("1000"), Currency.getInstance("IDR"))),
                eq(LocalDate.now()), eq(new BigDecimal("50")), eq(List.of("sari")));
        assertThat(saved).hasValue(1);
    }

    @Test
    void withdrawalShowsDomainErrorsAndDoesNotReportSuccess() {
        Investment investment = investment();
        when(service.investments()).thenReturn(List.of(investment));
        doThrow(new IllegalArgumentException("Amount exceeds the investment balance"))
                .when(service).withdraw(eq(investment.investmentId().value()), any());
        Dialog dialog = dialogs.moneyDialog(true, investment.investmentId().value(), saved::incrementAndGet,
                List.of(investment));
        field(dialog, "Amount").setValue("200");
        button(dialog, "Withdraw money").click();

        assertThat(descendants(dialog).filter(Span.class::isInstance).map(component -> ((Span) component).getText()))
                .contains("Amount exceeds the investment balance");
        assertThat(saved).hasValue(0);
    }

    @Test
    void closesOnlyTheBalanceShownInTheConfirmation() {
        Investment investment = investment();
        UUID id = investment.investmentId().value();
        when(service.investment(id)).thenReturn(Optional.of(investment));
        doThrow(new IllegalStateException("The balance changed. Refresh and confirm again."))
                .when(service).close(id, investment.investAmount());
        Dialog dialog = dialogs.closeInvestmentDialog(id, saved::incrementAndGet);
        button(dialog, "Close investment").click();
        assertThat(descendants(dialog).filter(Span.class::isInstance).map(component -> ((Span) component).getText()))
                .contains("The balance changed. Refresh and confirm again.");
        assertThat(saved).hasValue(0);
    }

    @Test
    void warnsBeforeAnInvestorAsksForTheWholeBalance() {
        Investment investment = investment();
        Dialog dialog = dialogs.requestDialog(investment,
                com.adp.bizora.investment.domain.InvestmentRequest.Type.WITHDRAW, saved::incrementAndGet);
        field(dialog, "Amount").setValue("100");
        button(dialog, "Send request").click();

        assertThat(descendants(dialog).filter(Span.class::isInstance).map(component -> ((Span) component).getText()))
                .anyMatch(text -> text.startsWith("Warning: you are withdrawing your whole investment"));
        assertThat(saved).hasValue(0);
        verifyNoInteractions(requests);

        button(dialog, "Send request").click();

        verify(requests).submit(investment.investmentId().value(),
                com.adp.bizora.investment.domain.InvestmentRequest.Type.WITHDRAW, investment.investAmount());
        assertThat(saved).hasValue(1);
    }

    @Test
    @SuppressWarnings("unchecked")
    void selectingAGroupedRequestOffersItsActions() {
        var requestService = mock(com.adp.bizora.investment.application.InvestmentRequestService.class);
        Investment investment = investment();
        var request = com.adp.bizora.investment.domain.InvestmentRequest.create(UUID.randomUUID(),
                investment.investmentId(), com.adp.bizora.investment.domain.InvestmentRequest.Type.CLOSE, null,
                "sari", Instant.now());
        var item = new com.adp.bizora.investment.application.InvestmentRequestService.Overview(request, investment);
        when(requestService.requests()).thenReturn(List.of(item));
        RequestsView view = new RequestsView(requestService, new MoneyFormat("IDR", "Rp", "id-ID", 0), dialogs);
        var browser = descendants(view).filter(com.adp.bizora.ui.component.ItemBrowser.class::isInstance)
                .map(com.adp.bizora.ui.component.ItemBrowser.class::cast).findFirst().orElseThrow();

        browser.select(item);

        assertThat(descendants(view).filter(Span.class::isInstance).map(span -> ((Span) span).getText()))
                .contains("Waiting (1)");
        assertThat(descendants(view).filter(Button.class::isInstance).map(button -> ((Button) button).getText()))
                .contains("Approve", "Reject");
    }

    @Test
    void linksAndUnlinksAccountNames() {
        Investment investment = investment();
        UUID id = investment.investmentId().value();
        when(service.investment(id)).thenReturn(Optional.of(investment));
        doAnswer(call -> {
            investment.linkUserAccount(new UserAccountName(call.getArgument(1)));
            return null;
        }).when(service).linkAccount(eq(id), any());
        doAnswer(call -> {
            investment.unlinkUserAccount(new UserAccountName(call.getArgument(1)));
            return null;
        }).when(service).unlinkAccount(eq(id), any());
        Dialog dialog = dialogs.accountsDialog(id, saved::incrementAndGet);
        field(dialog, "User account name").setValue("sari");
        contentButton(dialog, "Add account").click();
        assertThat(investment.userAccounts()).containsExactly(new UserAccountName("sari"));
        contentButton(dialog, "Remove").click();
        assertThat(investment.userAccounts()).isEmpty();
        assertThat(saved).hasValue(2);

        // The investor's sign-in account has no Remove button.
        investment.linkUserAccount(new UserAccountName("sari@example.com"));
        Dialog reopened = dialogs.accountsDialog(id, saved::incrementAndGet);
        assertThat(descendants(reopened).filter(Button.class::isInstance).map(button -> ((Button) button).getText()))
                .doesNotContain("Remove");
    }

    private static Investment investment() {
        return Investment.create(new InvestmentId(UUID.randomUUID()), new InvestorId("INV-001"),
                new InvestorName("Sari"), new EmailAddress("sari@example.com"), new PhoneNumber("08123456789"), new Money(new BigDecimal("100"), Currency.getInstance("IDR")),
                new InvestStart(LocalDate.of(2026, 1, 1)), new ProfitSharing(BigDecimal.ZERO), Instant.now());
    }

    private static TextField field(Dialog dialog, String label) {
        return descendants(dialog).filter(TextField.class::isInstance).map(TextField.class::cast)
                .filter(field -> label.equals(field.getLabel())).findFirst().orElseThrow();
    }

    private static Button button(Dialog dialog, String text) {
        return dialog.getFooter().getElement().getChildren()
                .flatMap(element -> element.getComponent().stream()).filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> text.equals(button.getText())).findFirst().orElseThrow();
    }

    private static Button contentButton(Dialog dialog, String text) {
        return descendants(dialog).filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> text.equals(button.getText())).findFirst().orElseThrow();
    }

    private static Stream<Component> descendants(Component root) {
        return Stream.concat(Stream.of(root), root.getChildren().flatMap(InvestmentDialogsTest::descendants));
    }
}
