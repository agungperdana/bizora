package com.adp.bizora.ui.loan;

import com.adp.bizora.loan.application.LoanService;
import com.adp.bizora.loan.domain.InterestTerms;
import com.adp.bizora.loan.domain.LenderName;
import com.adp.bizora.loan.domain.Loan;
import com.adp.bizora.loan.domain.LoanId;
import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.shared.money.Money;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.signin.SignedInUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LoansViewTest {
    private final LoanService service = mock(LoanService.class);
    private final LoanDialogs dialogs = mock(LoanDialogs.class);
    private final SignedInUser user = mock(SignedInUser.class);
    private final MoneyFormat money = new MoneyFormat("IDR", "Rp", "id-ID", 0);

    @Test
    void showsSavedLoansCurrencyTotalsAndHistoriesAndRefreshesSelectedLoan() {
        Loan idr = loan("Company bank", "IDR");
        Loan usd = loan("Other bank", "USD");
        when(service.loans()).thenReturn(List.of(idr, usd));
        when(user.may(Permission.LOAN_CREATE)).thenReturn(true);
        when(user.may(Permission.LOAN_RECORD_PAYMENT)).thenReturn(true);
        LoansView view = new LoansView(service, money, dialogs, user);
        assertThat(texts(view)).contains("Company bank", "Other bank", "Rp 100", "USD 100,00")
                .doesNotContain("Example data", "Rp 200");
        view.browser.select(idr);
        assertThat(texts(view)).contains("Installment history", "Payment history", "No payments recorded.");

        idr.recordPayment(new Money(new BigDecimal("100"), Currency.getInstance("IDR")), LocalDate.now(), "Done");
        view.refresh();
        assertThat(texts(view)).contains("Paid off", "Rp 0");
        assertThat(descendants(view).filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getText().equals("Record payment")))
                .allMatch(button -> !button.isEnabled());
    }

    @Test
    void viewOnlyUserHasNoVisibleMutationButtonsOrSampleData() {
        when(service.loans()).thenReturn(List.of());
        LoansView view = new LoansView(service, money, dialogs, user);
        assertThat(texts(view)).doesNotContain("Nusantara Bank", "Harbor Finance", "Example data");
        assertThat(descendants(view).filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> List.of("New loan", "Record payment").contains(button.getText())))
                .allMatch(button -> !button.isVisible());
        assertThat(texts(totals(view))).contains("Total loan · IDR", "Total outstanding · IDR", "Rp 0");
    }

    @Test
    void topTotalsSeparatePrincipalInterestAndOutstandingByCurrencyAndRefreshAfterPayments() {
        Loan first = loan("Company bank", "IDR");
        Currency idr = Currency.getInstance("IDR");
        Loan second = Loan.create(new LoanId(UUID.randomUUID()), new LenderName("Second bank"),
                new Money(new BigDecimal("200"), idr), 1,
                new InterestTerms(new Money(new BigDecimal("10"), idr), InterestTerms.Period.MONTH),
                LocalDate.now().minusMonths(1), null, List.of(LocalDate.now().plusMonths(1)));
        Loan usd = loan("Other bank", "USD");
        first.recordPayment(new Money(new BigDecimal("40"), idr), LocalDate.now(), null);
        when(service.loans()).thenReturn(List.of(first, second, usd));
        LoansView view = new LoansView(service, money, dialogs, user);
        assertThat(texts(totals(view))).contains("Total principal · IDR", "Rp 300", "Total loan · IDR", "Rp 310",
                "Total outstanding · IDR", "Rp 270", "Total loan · USD", "USD 100,00");

        view.browser.setFilter("Company bank");
        view.browser.select(first);
        assertThat(texts(totals(view))).contains("Rp 310", "Rp 270", "USD 100,00");
        second.recordPayment(second.scheduledTotal(), LocalDate.now(), null);
        view.refresh();
        assertThat(texts(totals(view))).contains("Rp 310", "Rp 60", "USD 100,00").doesNotContain("Rp 270");
    }

    @Test
    void searchesStatusesInTheSelectedLanguage() {
        UI ui = new UI();
        ui.setLocale(java.util.Locale.forLanguageTag("id-ID"));
        UI.setCurrent(ui);
        try {
            Loan paid = loan("Company bank", "IDR");
            paid.recordPayment(paid.scheduledTotal(), LocalDate.now(), null);
            when(service.loans()).thenReturn(List.of(paid));
            LoansView view = new LoansView(service, money, dialogs, user);
            view.browser.setFilter("lunas");
            assertThat(view.browser.visibleItems()).containsExactly(paid);
        } finally {
            UI.setCurrent(null);
        }
    }

    private static Loan loan(String lender, String currency) {
        Currency unit = Currency.getInstance(currency);
        return Loan.create(new LoanId(UUID.randomUUID()), new LenderName(lender),
                new Money(new BigDecimal("100"), unit), 1,
                new InterestTerms(Money.zero(unit), InterestTerms.Period.MONTH), LocalDate.now().minusMonths(1),
                null, List.of(LocalDate.now().plusMonths(1)));
    }

    private static List<String> texts(Component component) {
        return descendants(component).filter(Span.class::isInstance).map(Span.class::cast).map(Span::getText).toList();
    }

    private static Component totals(LoansView view) {
        return descendants(view).filter(component -> component.getElement().getClassList().contains("loan-totals"))
                .findFirst().orElseThrow();
    }

    private static Stream<Component> descendants(Component component) {
        return Stream.concat(Stream.of(component), component.getChildren().flatMap(LoansViewTest::descendants));
    }
}
