package com.adp.bizora.ui.loan;

import com.adp.bizora.loan.application.LoanService;
import com.adp.bizora.loan.domain.InterestTerms;
import com.adp.bizora.loan.domain.LenderName;
import com.adp.bizora.loan.domain.Loan;
import com.adp.bizora.loan.domain.LoanId;
import com.adp.bizora.shared.money.Money;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Notifications;
import com.adp.bizora.ui.component.Ui;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.TextField;
import org.springframework.stereotype.Component;

import javax.money.Monetary;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;
import java.util.UUID;

@Component
public class LoanDialogs {
    private final LoanService service;
    private final MoneyFormat money;

    public LoanDialogs(LoanService service, MoneyFormat money) {
        this.service = service;
        this.money = money;
    }

    public void newLoan(Runnable onSaved) {
        newLoanDialog(onSaved).open();
    }

    Dialog newLoanDialog(Runnable onSaved) {
        Dialog dialog = dialog("New loan");
        TextField lender = new TextField(Ui.translate("Lender name"));
        lender.setMaxLength(120);
        lender.setRequiredIndicatorVisible(true);
        TextField amount = new TextField(Ui.translate("Principal amount"));
        amount.setRequiredIndicatorVisible(true);
        ComboBox<Currency> currency = new ComboBox<>(Ui.translate("Currency"));
        currency.setItems(Currency.getAvailableCurrencies().stream()
                .filter(unit -> unit.getDefaultFractionDigits() >= 0)
                .sorted(Comparator.comparing(Currency::getCurrencyCode)).toList());
        currency.setItemLabelGenerator(Currency::getCurrencyCode);
        currency.setValue(Currency.getInstance(money.defaultCurrency().getCurrencyCode()));
        currency.setRequiredIndicatorVisible(true);
        TextField interest = new TextField(Ui.translate("Interest amount"));
        interest.setValue("0");
        interest.setRequiredIndicatorVisible(true);
        ComboBox<InterestTerms.Period> period = new ComboBox<>(Ui.translate("Interest period"));
        period.setItems(InterestTerms.Period.values());
        period.setItemLabelGenerator(value -> Ui.translate(LoanParts.period(value)));
        period.setValue(InterestTerms.Period.MONTH);
        period.setRequiredIndicatorVisible(true);
        DatePicker borrowed = new DatePicker(Ui.translate("Borrowed on"));
        borrowed.setValue(LocalDate.now());
        borrowed.setRequiredIndicatorVisible(true);
        Checkbox installmentPlan = new Checkbox(Ui.translate("Pay in installments"), true);
        DatePicker due = new DatePicker(Ui.translate("Due date"));
        due.setValue(LocalDate.now().plusMonths(1));
        due.setRequiredIndicatorVisible(true);
        due.setVisible(false);
        List<DatePicker> dates = new ArrayList<>();
        Div schedule = Ui.div("form-stack");
        Span error = error();
        Span preview = Ui.text("dialog-intro", "");
        preview.getElement().setAttribute("aria-live", "polite");
        Runnable updatePreview = () -> {
            try {
                Loan loan = draft(lender, amount, currency, interest, period, borrowed, due, installmentPlan, dates);
                preview.setText(Ui.translate("Total payable: {0} · Planned interest: {1}",
                        money.formatExact(loan.scheduledTotal()), money.formatExact(loan.scheduledInterestAmount()))
                        + loan.installmentAmount().map(value -> " · " + Ui.translate(
                                "Regular installment: {0} · Final installment: {1}", money.formatExact(value),
                                money.formatExact(loan.finalInstallmentAmount().orElseThrow()))).orElse(""));
            } catch (IllegalArgumentException e) {
                preview.setText(Ui.translate("Complete the loan terms to preview the payment plan."));
            }
        };
        Runnable renderSchedule = () -> {
            schedule.removeAll();
            for (int index = 0; index < dates.size(); index++) {
                DatePicker date = dates.get(index);
                date.setLabel(Ui.translate("Installment {0} due date", index + 1));
                schedule.add(date);
            }
            updatePreview.run();
        };
        Button addDate = new Button(Ui.translate("Add installment"), event -> {
            LocalDate previous = dates.isEmpty() ? borrowed.getValue() : dates.getLast().getValue();
            DatePicker date = new DatePicker();
            date.setRequiredIndicatorVisible(true);
            if (previous != null && period.getValue() != null) {
                date.setValue(nextDate(previous, period.getValue()));
            }
            date.addValueChangeListener(change -> updatePreview.run());
            dates.add(date);
            renderSchedule.run();
        });
        Button removeDate = new Button(Ui.translate("Remove last installment"), event -> {
            if (!dates.isEmpty()) {
                dates.removeLast();
                renderSchedule.run();
            }
        });
        Div controls = Ui.div("form-row", addDate, removeDate);
        installmentPlan.addValueChangeListener(event -> {
            schedule.setVisible(event.getValue());
            controls.setVisible(event.getValue());
            due.setVisible(!event.getValue());
            updatePreview.run();
        });
        lender.addValueChangeListener(event -> updatePreview.run());
        amount.addValueChangeListener(event -> updatePreview.run());
        currency.addValueChangeListener(event -> updatePreview.run());
        interest.addValueChangeListener(event -> updatePreview.run());
        period.addValueChangeListener(event -> updatePreview.run());
        borrowed.addValueChangeListener(event -> updatePreview.run());
        due.addValueChangeListener(event -> updatePreview.run());
        dialog.add(Ui.text("dialog-intro",
                        "Fixed interest is added once per installment. For a single payment, partial periods count in full."),
                Ui.div("form-stack", lender, Ui.div("form-row", amount, currency),
                        Ui.div("form-row", interest, period), borrowed, installmentPlan, due, schedule, controls,
                        preview, error));
        addDate.click();
        Button save = new Button(Ui.translate("Save loan"), event -> {
            try {
                Loan loan = draft(lender, amount, currency, interest, period, borrowed, due, installmentPlan, dates);
                service.create(loan.lenderName().value(), loan.amount(), loan.interestTerms(), loan.borrowedOn(),
                        loan.dueDate(), loan.installmentHistory().stream().map(item -> item.dueDate()).toList());
            } catch (IllegalArgumentException | IllegalStateException e) {
                error.setText(Ui.translate(e.getMessage()));
                return;
            }
            dialog.close();
            Notifications.success("Loan saved.");
            onSaved.run();
        });
        footer(dialog, save);
        return dialog;
    }

    private Loan draft(TextField lender, TextField amount, ComboBox<Currency> currency, TextField interest,
                       ComboBox<InterestTerms.Period> period, DatePicker borrowed, DatePicker due,
                       Checkbox plan, List<DatePicker> dates) {
        if (currency.getValue() == null || period.getValue() == null || borrowed.getValue() == null) {
            throw new IllegalArgumentException("Choose a currency, interest period, and borrowed date.");
        }
        if (plan.getValue() && (dates.isEmpty() || dates.stream().anyMatch(date -> date.getValue() == null))) {
            throw new IllegalArgumentException("Add a due date for every installment.");
        }
        if (!plan.getValue() && due.getValue() == null) {
            throw new IllegalArgumentException("Please choose a due date.");
        }
        return Loan.create(new LoanId(UUID.randomUUID()), new LenderName(lender.getValue()),
                parse(amount.getValue(), currency.getValue()), plan.getValue() ? dates.size() : 0,
                new InterestTerms(parse(interest.getValue(), currency.getValue()), period.getValue()),
                borrowed.getValue(), plan.getValue() ? null : due.getValue(),
                plan.getValue() ? dates.stream().map(DatePicker::getValue).toList() : List.of());
    }

    public void payment(UUID id, Runnable onSaved) {
        Loan loan = service.loan(id).orElse(null);
        if (loan == null || loan.isPaidOff()) {
            Notifications.info("This loan is no longer available for payment. Refresh and try again.");
            onSaved.run();
            return;
        }
        paymentDialog(loan, onSaved).open();
    }

    public void details(UUID id) {
        Loan loan = service.loan(id).orElse(null);
        if (loan == null) {
            Notifications.info("Loan not found");
            return;
        }
        Dialog dialog = dialog("Loan details");
        dialog.add(Ui.div("form-stack", LoanParts.details(loan, money)));
        dialog.getFooter().add(new Button(Ui.translate("Close"), event -> dialog.close()));
        dialog.open();
    }

    Dialog paymentDialog(Loan loan, Runnable onSaved) {
        Dialog dialog = dialog("Record payment");
        TextField amount = new TextField(Ui.translate("Amount"));
        amount.setRequiredIndicatorVisible(true);
        amount.setHelperText(Ui.translate("Outstanding balance: {0}", money.formatExact(loan.outstandingBalance())));
        DatePicker date = new DatePicker(Ui.translate("Payment date"));
        date.setValue(LocalDate.now());
        date.setMin(loan.borrowedOn());
        date.setRequiredIndicatorVisible(true);
        TextField note = new TextField(Ui.translate("Note (optional)"));
        note.setMaxLength(500);
        Span error = error();
        dialog.add(Ui.text("dialog-intro",
                        "This records a payment; it does not transfer funds. Payments cover the earliest installments first."),
                Ui.text("dialog-intro", loan.lenderName().value()), Ui.div("form-stack", amount, date, note, error));
        Button save = new Button(Ui.translate("Record payment"), event -> {
            try {
                if (date.getValue() == null) {
                    throw new IllegalArgumentException("Please choose a payment date.");
                }
                service.recordPayment(loan.loanId().value(), parse(amount.getValue(), loan.amount().currency()),
                        date.getValue(), note.getValue());
            } catch (IllegalArgumentException | IllegalStateException e) {
                error.setText(Ui.translate(e.getMessage()));
                return;
            }
            dialog.close();
            Notifications.success("Payment recorded.");
            onSaved.run();
        });
        footer(dialog, save);
        return dialog;
    }

    private Money parse(String value, Currency currency) {
        return new Money(money.parseExact(value, Monetary.getCurrency(currency.getCurrencyCode()))
                .getNumber().numberValueExact(BigDecimal.class), currency);
    }

    private static LocalDate nextDate(LocalDate previous, InterestTerms.Period period) {
        return switch (period) {
            case DAY -> previous.plusDays(1);
            case WEEK -> previous.plusWeeks(1);
            case MONTH -> previous.plusMonths(1);
            case YEAR -> previous.plusYears(1);
        };
    }

    private static Dialog dialog(String title) {
        Dialog dialog = new Dialog();
        dialog.addClassName("app-dialog");
        dialog.setHeaderTitle(Ui.translate(title));
        return dialog;
    }

    private static Span error() {
        Span error = Ui.text("dialog-error", "");
        error.getElement().setAttribute("role", "alert");
        return error;
    }

    private static void footer(Dialog dialog, Button save) {
        save.addClassName("accent-button");
        dialog.getFooter().add(save, new Button(Ui.translate("Cancel"), event -> dialog.close()));
    }
}
