package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.InsufficientBalanceException;
import com.adp.bizora.investment.InvestmentException;
import com.adp.bizora.investment.InvestmentService;
import com.adp.bizora.investment.InvestorSummary;
import com.adp.bizora.investment.TransactionRecord;
import com.adp.bizora.investment.TransactionType;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Notifications;
import com.adp.bizora.ui.component.Ui;
import com.vaadin.flow.component.HasValidation;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Records money an investor adds to, or withdraws from, the business.
 */
class MoneyDialog extends Dialog {

    final ComboBox<InvestorSummary> investor = new ComboBox<>("Investor");
    final TextField amount = new TextField("Amount");
    final DatePicker date = new DatePicker("Date");
    final TextArea note = new TextArea("Note (optional)");
    final Button save;

    private final InvestmentService service;
    private final MoneyFormat money;
    private final boolean withdrawal;
    private final Runnable onSaved;

    MoneyDialog(InvestmentService service, MoneyFormat money, TransactionType type, Long investorId,
                Runnable onSaved) {
        this.service = service;
        this.money = money;
        this.withdrawal = type == TransactionType.WITHDRAWAL;
        this.onSaved = onSaved;
        addClassName("app-dialog");
        addClassName(withdrawal ? "dialog-withdraw" : "dialog-deposit");
        setHeaderTitle(withdrawal ? "Withdraw money" : "Add money");

        List<InvestorSummary> investors = service.investors();
        investor.setItems(investors);
        investor.setItemLabelGenerator(InvestorSummary::name);
        investor.setPlaceholder("Choose an investor");
        investor.setRequiredIndicatorVisible(true);
        if (investorId != null) {
            investors.stream().filter(item -> item.id() == investorId).findFirst().ifPresent(investor::setValue);
        }
        investor.addValueChangeListener(event -> {
            investor.setInvalid(false);
            amount.setInvalid(false);
            updateHelper();
        });

        Span currency = Ui.text("currency-prefix", money.symbol());
        amount.setPrefixComponent(currency);
        amount.setPlaceholder("0");
        amount.setRequiredIndicatorVisible(true);
        amount.setAllowedCharPattern("[0-9.,\\s]");
        amount.addValueChangeListener(event -> {
            amount.setInvalid(false);
            if (event.isFromClient() && !event.getValue().isBlank()) {
                try {
                    amount.setValue(money.number(money.parse(event.getValue())));
                } catch (IllegalArgumentException ignored) {
                    // Reported when saving.
                }
            }
        });

        LocalDate today = LocalDate.now();
        date.setValue(today);
        date.setMax(today);
        date.setLocale(Locale.UK);
        date.setRequiredIndicatorVisible(true);
        date.addValueChangeListener(event -> date.setInvalid(false));

        note.setMaxLength(500);
        note.setPlaceholder(withdrawal ? "For example, returned by bank transfer" : "For example, bank transfer");
        note.addValueChangeListener(event -> note.setInvalid(false));

        for (HasValidation field : List.<HasValidation>of(investor, amount, date, note)) {
            field.setManualValidation(true);
        }
        investor.setWidthFull();
        amount.setWidthFull();
        date.setWidthFull();
        note.setWidthFull();
        updateHelper();

        add(Ui.text("dialog-intro", withdrawal
                        ? "Record money an investor takes back out of your business."
                        : "Record money an investor puts into your business."),
                Ui.div("form-stack", investor, amount, date, note));

        Button cancel = new Button("Cancel", event -> close());
        save = new Button(withdrawal ? "Withdraw money" : "Add money", event -> save());
        save.addClassName("accent-button");
        getFooter().add(save, cancel);
    }

    private void updateHelper() {
        InvestorSummary selected = investor.getValue();
        if (!withdrawal) {
            amount.setHelperText("For example, " + money.number(new BigDecimal("10000000")));
        } else if (selected == null) {
            amount.setHelperText("Choose an investor to see how much they can withdraw.");
        } else {
            amount.setHelperText("Available to withdraw: " + money.format(selected.balance()));
        }
    }

    void save() {
        InvestorSummary selected = investor.getValue();
        if (selected == null) {
            showError(investor, "Please choose an investor.");
            return;
        }
        BigDecimal value;
        try {
            value = money.parse(amount.getValue());
        } catch (IllegalArgumentException e) {
            showError(amount, e.getMessage());
            return;
        }
        try {
            TransactionRecord saved = withdrawal
                    ? service.withdraw(selected.id(), value, date.getValue(), note.getValue())
                    : service.addMoney(selected.id(), value, date.getValue(), note.getValue());
            close();
            Notifications.success(withdrawal
                    ? saved.investorName() + " withdrew " + money.format(saved.amount()) + "."
                    : "Added " + money.format(saved.amount()) + " from " + saved.investorName() + ".");
            onSaved.run();
        } catch (InsufficientBalanceException e) {
            showError(amount, e.available().signum() == 0
                    ? selected.name() + " has no money left to withdraw."
                    : "Only " + money.format(e.available()) + " is available to withdraw.");
        } catch (InvestmentException e) {
            showError(switch (e.field()) {
                case INVESTOR -> investor;
                case DATE -> date;
                case NOTE -> note;
                default -> amount;
            }, e.getMessage());
        }
    }

    private static void showError(HasValidation field, String message) {
        field.setErrorMessage(message);
        field.setInvalid(true);
    }
}
