package com.adp.bizora.ui.loan;

import com.adp.bizora.loan.application.LoanService;
import com.adp.bizora.loan.domain.InterestTerms;
import com.adp.bizora.loan.domain.LenderName;
import com.adp.bizora.loan.domain.Loan;
import com.adp.bizora.loan.domain.LoanId;
import com.adp.bizora.shared.money.Money;
import com.adp.bizora.ui.component.MoneyFormat;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.TextField;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class LoanDialogsTest {
    private final LoanService service = mock(LoanService.class);
    private final LoanDialogs dialogs = new LoanDialogs(service, new MoneyFormat("IDR", "Rp", "id-ID", 0));
    private final AtomicInteger saved = new AtomicInteger();

    @BeforeEach
    void setUp() {
        UI.setCurrent(new UI());
    }

    @AfterEach
    void tearDown() {
        UI.setCurrent(null);
    }

    @Test
    void createsLoanWithExplicitScheduleAndShowsPreview() {
        Dialog dialog = dialogs.newLoanDialog(saved::incrementAndGet);
        field(dialog, "Lender name").setValue("Company bank");
        field(dialog, "Principal amount").setValue("1.000");
        field(dialog, "Interest amount").setValue("20");
        contentButton(dialog, "Add installment").click();
        date(dialog, "Installment 1 due date").setValue(LocalDate.now().plusDays(10));
        date(dialog, "Installment 2 due date").setValue(LocalDate.now().plusDays(20));
        assertThat(texts(dialog)).anyMatch(value -> value.contains("Total payable: Rp 1.040"));
        footerButton(dialog, "Save loan").click();
        verify(service).create("Company bank", money("1000"), terms("20"), LocalDate.now(), null,
                List.of(LocalDate.now().plusDays(10), LocalDate.now().plusDays(20)));
        assertThat(saved).hasValue(1);
    }

    @Test
    void singlePaymentUsesOnlyTheLoanDueDate() {
        Dialog dialog = dialogs.newLoanDialog(saved::incrementAndGet);
        field(dialog, "Lender name").setValue("Company bank");
        field(dialog, "Principal amount").setValue("100");
        descendants(dialog).filter(Checkbox.class::isInstance).map(Checkbox.class::cast)
                .findFirst().orElseThrow().setValue(false);
        date(dialog, "Due date").setValue(LocalDate.now().plusMonths(2));
        footerButton(dialog, "Save loan").click();
        verify(service).create("Company bank", money("100"), terms("0"), LocalDate.now(),
                LocalDate.now().plusMonths(2), List.of());
    }

    @Test
    void invalidScheduleDoesNotSaveOrReportSuccess() {
        Dialog dialog = dialogs.newLoanDialog(saved::incrementAndGet);
        field(dialog, "Lender name").setValue("Company bank");
        field(dialog, "Principal amount").setValue("100");
        contentButton(dialog, "Remove last installment").click();
        footerButton(dialog, "Save loan").click();
        assertThat(texts(dialog)).contains("Add a due date for every installment.");
        verifyNoInteractions(service);
        assertThat(saved).hasValue(0);
    }

    @Test
    void recordsExactPaymentAndDisplaysRejectedPaymentsWithoutSuccess() {
        Loan loan = Loan.create(new LoanId(UUID.randomUUID()), new LenderName("Bank"), money("100"), 3,
                terms("0"), LocalDate.now(), null,
                List.of(LocalDate.now().plusMonths(1), LocalDate.now().plusMonths(2), LocalDate.now().plusMonths(3)));
        Dialog dialog = dialogs.paymentDialog(loan, saved::incrementAndGet);
        field(dialog, "Amount").setValue("33,34");
        footerButton(dialog, "Record payment").click();
        verify(service).recordPayment(loan.loanId().value(), money("33.34"), LocalDate.now(), "");
        assertThat(saved).hasValue(1);

        doThrow(new IllegalArgumentException("Payment exceeds the outstanding balance"))
                .when(service).recordPayment(any(), any(), any(), any());
        Dialog rejected = dialogs.paymentDialog(loan, saved::incrementAndGet);
        field(rejected, "Amount").setValue("101");
        footerButton(rejected, "Record payment").click();
        assertThat(texts(rejected)).contains("Payment exceeds the outstanding balance");
        assertThat(saved).hasValue(1);
    }

    private static TextField field(Dialog dialog, String label) {
        return descendants(dialog).filter(TextField.class::isInstance).map(TextField.class::cast)
                .filter(field -> field.getLabel().equals(label)).findFirst().orElseThrow();
    }

    private static DatePicker date(Dialog dialog, String label) {
        return descendants(dialog).filter(DatePicker.class::isInstance).map(DatePicker.class::cast)
                .filter(field -> field.getLabel().equals(label)).findFirst().orElseThrow();
    }

    private static Button contentButton(Dialog dialog, String text) {
        return descendants(dialog).filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getText().equals(text)).findFirst().orElseThrow();
    }

    private static Button footerButton(Dialog dialog, String text) {
        return dialog.getFooter().getElement().getChildren().flatMap(element -> element.getComponent().stream())
                .filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getText().equals(text)).findFirst().orElseThrow();
    }

    private static List<String> texts(Component component) {
        return descendants(component).filter(Span.class::isInstance).map(Span.class::cast).map(Span::getText).toList();
    }

    private static Stream<Component> descendants(Component component) {
        return Stream.concat(Stream.of(component), component.getChildren().flatMap(LoanDialogsTest::descendants));
    }

    private static Money money(String value) {
        return new Money(new BigDecimal(value), Currency.getInstance("IDR"));
    }

    private static InterestTerms terms(String value) {
        return new InterestTerms(money(value), InterestTerms.Period.MONTH);
    }
}
