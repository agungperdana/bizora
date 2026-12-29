package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.application.InvestmentService;
import com.adp.bizora.investment.application.InvestmentSummary;
import com.adp.bizora.investment.application.OpenInvestment;
import com.adp.bizora.investment.domain.EmailAddress;
import com.adp.bizora.investment.domain.IdentityNumber;
import com.adp.bizora.investment.domain.InvestmentException;
import com.adp.bizora.investment.domain.Investor;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Notifications;
import com.adp.bizora.ui.component.Ui;
import com.vaadin.flow.component.HasValidation;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;

import javax.money.CurrencyUnit;
import javax.money.MonetaryAmount;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Records a new investment: who the investor is, and how much they invest at the start.
 */
class NewInvestmentDialog extends Dialog {

    final TextField identityNumber = new TextField("Identity number");
    final TextField name = new TextField("Investor name");
    final TextField email = new TextField("Email (optional)");
    final TextField phone = new TextField("Phone (optional)");
    final TextField amount = new TextField("Initial investment");
    final ComboBox<CurrencyUnit> currency = new ComboBox<>("Currency");
    final DatePicker date = new DatePicker("Invested on");
    final Button save = new Button("Save investment", event -> save());

    private final InvestmentService service;
    private final MoneyFormat money;
    private final Consumer<InvestmentSummary> onOpened;
    private final Span currencyPrefix = Ui.text("currency-prefix", "");

    NewInvestmentDialog(InvestmentService service, MoneyFormat money, Consumer<InvestmentSummary> onOpened) {
        this.service = service;
        this.money = money;
        this.onOpened = onOpened;
        addClassName("app-dialog");
        addClassName("dialog-deposit");
        setHeaderTitle("New investment");

        identityNumber.setRequiredIndicatorVisible(true);
        identityNumber.setMaxLength(IdentityNumber.MAX_LENGTH + 10);
        identityNumber.setPlaceholder("For example, 3174 0123 4567 0001");
        identityNumber.setHelperText("National identity number (NIK), passport, or other ID");
        identityNumber.setAutofocus(true);
        name.setRequiredIndicatorVisible(true);
        name.setMaxLength(Investor.MAX_NAME_LENGTH);
        name.setPlaceholder("For example, Sari Wulandari");
        email.setMaxLength(EmailAddress.MAX_LENGTH);
        email.setPlaceholder("sari@example.com");
        phone.setMaxLength(30);
        phone.setPlaceholder("0812 3456 7890 or (021) 555 0100");
        phone.setHelperText("Mobile or landline");
        phone.setValueChangeMode(ValueChangeMode.LAZY);
        phone.addValueChangeListener(event -> showPhoneType(event.getValue()));

        currency.setItems(money.currencies());
        currency.setItemLabelGenerator(money::currencyLabel);
        currency.setValue(money.defaultCurrency());
        currency.setRequiredIndicatorVisible(true);
        currency.addValueChangeListener(event -> {
            currency.setInvalid(false);
            if (event.getValue() != null) {
                currencyPrefix.setText(money.symbol(event.getValue()));
            }
        });
        currencyPrefix.setText(money.symbol(money.defaultCurrency()));
        amount.setPrefixComponent(currencyPrefix);
        amount.setPlaceholder("0");
        amount.setRequiredIndicatorVisible(true);
        amount.setAllowedCharPattern("[0-9.,\\s]");
        amount.addValueChangeListener(event -> {
            if (event.isFromClient() && !event.getValue().isBlank() && currency.getValue() != null) {
                try {
                    amount.setValue(money.number(money.parse(event.getValue(), currency.getValue())));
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

        List<HasValidation> fields = List.of(identityNumber, name, email, phone, amount, currency, date);
        for (HasValidation field : fields) {
            field.setManualValidation(true);
        }
        for (var field : List.of(identityNumber, name, email, phone, amount)) {
            field.setWidthFull();
            field.addValueChangeListener(event -> field.setInvalid(false));
        }
        currency.setWidthFull();
        date.setWidthFull();
        date.addValueChangeListener(event -> date.setInvalid(false));

        add(Ui.text("dialog-intro", "Record who invests in your business and how much they put in at the start."),
                Ui.div("form-stack",
                        Ui.text("form-heading", "Investor"), identityNumber, name, email, phone,
                        Ui.text("form-heading", "Investment"),
                        Ui.div("form-row", amount, currency), date));

        Button cancel = new Button("Cancel", event -> close());
        save.addClassName("accent-button");
        getFooter().add(save, cancel);
    }

    private void showPhoneType(String value) {
        phone.setHelperText(value == null || value.isBlank() ? "Mobile or landline"
                : service.phoneType(value).map(type -> type.label() + " number")
                .orElse("This doesn't look like a phone number yet."));
    }

    void save() {
        CurrencyUnit chosen = currency.getValue();
        if (chosen == null) {
            showError(currency, "Please choose a currency.");
            return;
        }
        MonetaryAmount initial;
        try {
            initial = money.parse(amount.getValue(), chosen);
        } catch (IllegalArgumentException e) {
            showError(amount, e.getMessage());
            return;
        }
        try {
            InvestmentSummary opened = service.open(new OpenInvestment(identityNumber.getValue(), name.getValue(),
                    email.getValue(), phone.getValue(), initial, date.getValue()));
            close();
            Notifications.success("Welcome aboard, " + opened.investorName() + "! "
                    + money.format(opened.initialAmount()) + " recorded.");
            onOpened.accept(opened);
        } catch (InvestmentException e) {
            showError(switch (e.field()) {
                case IDENTITY_NUMBER -> identityNumber;
                case EMAIL -> email;
                case PHONE -> phone;
                case CURRENCY -> currency;
                case DATE -> date;
                case AMOUNT -> amount;
                default -> name;
            }, e.getMessage());
        }
    }

    private static void showError(HasValidation field, String message) {
        field.setErrorMessage(message);
        field.setInvalid(true);
    }
}
