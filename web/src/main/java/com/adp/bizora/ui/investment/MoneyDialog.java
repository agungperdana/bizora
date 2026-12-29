package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.application.Activity;
import com.adp.bizora.investment.application.InvestmentService;
import com.adp.bizora.investment.application.InvestmentSummary;
import com.adp.bizora.investment.domain.InsufficientBalanceException;
import com.adp.bizora.investment.domain.InvestmentException;
import com.adp.bizora.investment.domain.InvestmentId;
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

import javax.money.CurrencyUnit;
import javax.money.MonetaryAmount;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Records money an investor adds to, or withdraws from, an investment. Amounts are in the investment's currency.
 */
class MoneyDialog extends Dialog {

    final ComboBox<InvestmentSummary> investment = new ComboBox<>("Investment");
    final TextField amount = new TextField("Amount");
    final DatePicker date = new DatePicker("Date");
    final TextArea note = new TextArea("Note (optional)");
    final Button save;

    private final InvestmentService service;
    private final MoneyFormat money;
    private final boolean withdrawal;
    private final Runnable onSaved;
    private final Span currencyPrefix = Ui.text("currency-prefix", "");

    MoneyDialog(InvestmentService service, MoneyFormat money, boolean withdrawal, InvestmentId investmentId,
                Runnable onSaved) {
        this.service = service;
        this.money = money;
        this.withdrawal = withdrawal;
        this.onSaved = onSaved;
        addClassName("app-dialog");
        addClassName(withdrawal ? "dialog-withdraw" : "dialog-deposit");
        setHeaderTitle(withdrawal ? "Withdraw money" : "Add money");

        List<InvestmentSummary> investments = service.investments();
        investment.setItems(investments);
        investment.setItemLabelGenerator(item -> item.investorName() + " · " + item.currency().getCurrencyCode());
        investment.setPlaceholder("Choose an investment");
        investment.setRequiredIndicatorVisible(true);
        if (investmentId != null) {
            investments.stream().filter(item -> item.id().equals(investmentId)).findFirst()
                    .ifPresent(investment::setValue);
        }
        investment.addValueChangeListener(event -> {
            investment.setInvalid(false);
            amount.setInvalid(false);
            update();
        });

        amount.setPrefixComponent(currencyPrefix);
        amount.setPlaceholder("0");
        amount.setRequiredIndicatorVisible(true);
        amount.setAllowedCharPattern("[0-9.,\\s]");
        amount.addValueChangeListener(event -> {
            amount.setInvalid(false);
            if (event.isFromClient() && !event.getValue().isBlank()) {
                try {
                    amount.setValue(money.number(money.parse(event.getValue(), currency())));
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

        for (HasValidation field : List.<HasValidation>of(investment, amount, date, note)) {
            field.setManualValidation(true);
        }
        investment.setWidthFull();
        amount.setWidthFull();
        date.setWidthFull();
        note.setWidthFull();
        update();

        add(Ui.text("dialog-intro", withdrawal
                        ? "Record money an investor takes back out of your business."
                        : "Record more money an investor puts into your business."),
                Ui.div("form-stack", investment, amount, date, note));

        Button cancel = new Button("Cancel", event -> close());
        save = new Button(withdrawal ? "Withdraw money" : "Add money", event -> save());
        save.addClassName("accent-button");
        getFooter().add(save, cancel);
    }

    /** The selected investment's currency, or the default currency before one is chosen. */
    private CurrencyUnit currency() {
        InvestmentSummary selected = investment.getValue();
        return selected == null ? money.defaultCurrency() : selected.currency();
    }

    private void update() {
        InvestmentSummary selected = investment.getValue();
        currencyPrefix.setText(money.symbol(currency()));
        if (!withdrawal) {
            amount.setHelperText("For example, " + money.number(new BigDecimal("10000000"), currency()));
        } else if (selected == null) {
            amount.setHelperText("Choose an investment to see how much can be withdrawn.");
        } else {
            amount.setHelperText("Available to withdraw: " + money.format(selected.balance()));
        }
    }

    void save() {
        InvestmentSummary selected = investment.getValue();
        if (selected == null) {
            showError(investment, "Please choose an investment.");
            return;
        }
        MonetaryAmount value;
        try {
            value = money.parse(amount.getValue(), selected.currency());
        } catch (IllegalArgumentException e) {
            showError(amount, e.getMessage());
            return;
        }
        try {
            Activity saved = withdrawal
                    ? service.withdraw(selected.id(), value, date.getValue(), note.getValue())
                    : service.topUp(selected.id(), value, date.getValue(), note.getValue());
            close();
            Notifications.success(withdrawal
                    ? saved.investorName() + " withdrew " + money.format(saved.amount()) + "."
                    : "Added " + money.format(saved.amount()) + " from " + saved.investorName() + ".");
            onSaved.run();
        } catch (InsufficientBalanceException e) {
            showError(amount, e.available().isZero()
                    ? selected.investorName() + " has no money left to withdraw."
                    : "Only " + money.format(e.available()) + " is available to withdraw.");
        } catch (InvestmentException e) {
            showError(switch (e.field()) {
                case INVESTMENT -> investment;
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
