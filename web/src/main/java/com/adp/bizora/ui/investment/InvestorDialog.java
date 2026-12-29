package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.InvestmentException;
import com.adp.bizora.investment.InvestmentService;
import com.adp.bizora.investment.InvestorSummary;
import com.adp.bizora.investment.NewInvestor;
import com.adp.bizora.ui.component.Notifications;
import com.adp.bizora.ui.component.Ui;
import com.vaadin.flow.component.HasValidation;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;

import java.util.List;
import java.util.function.Consumer;

/**
 * Asks for a new investor's details. Only the name is required.
 */
class InvestorDialog extends Dialog {

    final TextField name = new TextField("Name");
    final TextField phone = new TextField("Phone (optional)");
    final TextField email = new TextField("Email (optional)");
    final TextArea note = new TextArea("Note (optional)");
    final Button save = new Button("Add investor", event -> save());

    private final InvestmentService service;
    private final Consumer<InvestorSummary> onAdded;

    InvestorDialog(InvestmentService service, Consumer<InvestorSummary> onAdded) {
        this.service = service;
        this.onAdded = onAdded;
        addClassName("app-dialog");
        setHeaderTitle("Add an investor");

        name.setRequiredIndicatorVisible(true);
        name.setMaxLength(120);
        name.setPlaceholder("For example, Sari Wulandari");
        name.setAutofocus(true);
        phone.setMaxLength(40);
        phone.setPlaceholder("0812 3456 7890");
        email.setMaxLength(160);
        email.setPlaceholder("sari@example.com");
        note.setMaxLength(500);
        note.setPlaceholder("Anything worth remembering about this investor");
        for (HasValidation field : List.<HasValidation>of(name, phone, email, note)) {
            field.setManualValidation(true);
        }
        name.addValueChangeListener(event -> name.setInvalid(false));
        email.addValueChangeListener(event -> email.setInvalid(false));
        for (var field : List.of(name, phone, email)) {
            field.setWidthFull();
        }
        note.setWidthFull();

        add(Ui.text("dialog-intro", "Someone who puts money into your business. You can add their money next."),
                Ui.div("form-stack", name, phone, email, note));

        Button cancel = new Button("Cancel", event -> close());
        save.addClassName("accent-button");
        getFooter().add(save, cancel);
    }

    void save() {
        try {
            InvestorSummary added = service.addInvestor(
                    new NewInvestor(name.getValue(), phone.getValue(), email.getValue(), note.getValue()));
            close();
            Notifications.success("Welcome aboard, " + added.name() + "!");
            onAdded.accept(added);
        } catch (InvestmentException e) {
            HasValidation field = switch (e.field()) {
                case PHONE -> phone;
                case EMAIL -> email;
                case NOTE -> note;
                default -> name;
            };
            field.setErrorMessage(e.getMessage());
            field.setInvalid(true);
        }
    }
}
