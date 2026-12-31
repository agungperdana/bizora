package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.domain.Investment;
import com.adp.bizora.investment.domain.UserAccountName;
import com.adp.bizora.investment.application.InvestmentService;
import com.adp.bizora.shared.money.Money;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Notifications;
import com.adp.bizora.ui.component.Ui;
import com.vaadin.flow.component.button.Button;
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
import java.util.Comparator;
import java.util.Currency;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import com.adp.bizora.investment.application.InvestmentRequestService;
import com.adp.bizora.investment.domain.InvestmentRequest;
import org.springframework.security.access.AccessDeniedException;

@Component
public class InvestmentDialogs {
    private final InvestmentService service;
    private final MoneyFormat money;

    private static final String ACCOUNTS_INTRO =
            "Link up to three account names. Users with these names can see this investment.";

    private final InvestmentRequestService requests;

    public InvestmentDialogs(InvestmentService service, MoneyFormat money, InvestmentRequestService requests) {
        this.service = service;
        this.money = money;
        this.requests = requests;
    }

    /** The investor's request to add or withdraw money, or to close the investment. */
    void request(Investment investment, InvestmentRequest.Type type, Runnable onSaved) {
        requestDialog(investment, type, onSaved).open();
    }

    Dialog requestDialog(Investment investment, InvestmentRequest.Type type, Runnable onSaved) {
        String title = switch (type) {
            case ADD_MONEY -> "Request to add money";
            case WITHDRAW -> "Request withdrawal";
            case CLOSE -> "Request closing";
        };
        Dialog dialog = dialog(title);
        TextField amount = new TextField(Ui.translate("Amount"));
        Span error = errorMessage();
        boolean closing = type == InvestmentRequest.Type.CLOSE;
        Span warning = Ui.text("dialog-error", "");
        warning.getElement().setAttribute("role", "alert");
        // Set once the investor has seen the warning, so that the next click sends the request.
        boolean[] warned = {false};
        amount.addValueChangeListener(event -> {
            warned[0] = false;
            warning.setText("");
        });
        dialog.add(Ui.text("dialog-intro", closing
                        ? "Staff will review your request. Once closed, your account is disabled."
                        : "Staff will review your request before anything changes."),
                Ui.div("form-stack", closing ? new com.vaadin.flow.component.Component[]{error}
                        : new com.vaadin.flow.component.Component[]{amount, warning, error}));
        Button send = new Button(Ui.translate("Send request"), event -> {
            try {
                Money value = closing ? null : parse(amount.getValue(), investment.investAmount().currency());
                if (type == InvestmentRequest.Type.WITHDRAW && !warned[0]
                        && value.amount().compareTo(investment.investAmount().amount()) == 0) {
                    warned[0] = true;
                    error.setText("");
                    warning.setText("Warning: you are withdrawing your whole investment. Once approved, it is "
                            + "closed and your account is disabled. Send the request again to confirm.");
                    return;
                }
                requests.submit(investment.investmentId().value(), type, value);
            } catch (IllegalArgumentException | IllegalStateException e) {
                error.setText(Ui.translate(e.getMessage()));
                return;
            }
            dialog.close();
            Notifications.success("Request sent.");
            onSaved.run();
        });
        footer(dialog, send);
        return dialog;
    }

    void approveRequest(UUID id, Runnable onSaved) {
        confirmDialog("Approve request", "This records the requested change on the investment. "
                + "It does not transfer funds.", "Request approved.", () -> requests.approve(id), onSaved).open();
    }

    void rejectRequest(UUID id, Runnable onSaved) {
        TextField reason = new TextField(Ui.translate("Reason (optional)"));
        reason.setMaxLength(500);
        Dialog dialog = confirmDialog("Reject request", "The investor sees that the request was rejected.",
                "Request rejected.", () -> requests.reject(id, reason.getValue()), onSaved);
        dialog.add(Ui.div("form-stack", reason));
        dialog.open();
    }

    public void newInvestment(Runnable onSaved) {
        newInvestmentDialog(onSaved).open();
    }

    Dialog newInvestmentDialog(Runnable onSaved) {
        return newInvestmentDialog(onSaved, new LinkedHashSet<>());
    }

    Dialog newInvestmentDialog(Runnable onSaved, Set<UserAccountName> accounts) {
        Dialog dialog = dialog("New investment");
        TextField investorId = new TextField(Ui.translate("Investor ID"));
        investorId.setMaxLength(50);
        Button manageAccounts = new Button(Ui.translate("User accounts ({0})", accounts.size()));
        manageAccounts.addClickListener(event -> pendingAccountsDialog(accounts,
                () -> manageAccounts.setText(Ui.translate("User accounts ({0})", accounts.size()))).open());
        TextField name = new TextField(Ui.translate("Investor name"));
        TextField email = new TextField(Ui.translate("Email"));
        TextField phone = new TextField(Ui.translate("Phone"));
        TextField amount = new TextField(Ui.translate("Initial investment"));
        TextField profit = new TextField(Ui.translate("Profit sharing (%)"));
        profit.setValue("50");
        Stream.of(investorId, name, email, phone, amount, profit)
                .forEach(field -> field.setRequiredIndicatorVisible(true));
        ComboBox<Currency> currency = new ComboBox<>(Ui.translate("Currency"));
        currency.setItems(Currency.getAvailableCurrencies().stream()
                .filter(item -> item.getDefaultFractionDigits() >= 0)
                .sorted(Comparator.comparing(Currency::getCurrencyCode)).toList());
        currency.setItemLabelGenerator(Currency::getCurrencyCode);
        currency.setValue(Currency.getInstance(money.defaultCurrency().getCurrencyCode()));
        DatePicker start = new DatePicker(Ui.translate("Start date"));
        start.setValue(LocalDate.now());
        currency.setRequiredIndicatorVisible(true);
        start.setRequiredIndicatorVisible(true);
        Span error = errorMessage();
        dialog.add(Ui.div("form-stack", investorId, name, email, phone, Ui.div("form-row", amount, currency),
                profit, start, manageAccounts, error));
        Button save = new Button(Ui.translate("Save investment"), event -> {
            try {
                if (currency.getValue() == null) {
                    throw new IllegalArgumentException("Please choose a currency.");
                }
                if (start.getValue() == null) {
                    throw new IllegalArgumentException("Please choose a start date.");
                }
                BigDecimal percentage;
                try {
                    percentage = new BigDecimal(profit.getValue().strip().replace(',', '.'));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Please enter a valid profit-sharing percentage.", e);
                }
                service.create(investorId.getValue(), name.getValue(), email.getValue(), phone.getValue(),
                        parse(amount.getValue(), currency.getValue()), start.getValue(), percentage,
                        names(accounts));
            } catch (IllegalArgumentException | IllegalStateException e) {
                error.setText(Ui.translate(e.getMessage()));
                return;
            }
            dialog.close();
            Notifications.success("Investment saved.");
            onSaved.run();
        });
        footer(dialog, save);
        return dialog;
    }

    public void money(boolean withdrawal, UUID selectedId, Runnable onSaved) {
        List<Investment> investments = service.investments().stream().filter(item -> !item.isClosed()).toList();
        if (selectedId != null && investments.stream()
                .noneMatch(item -> item.investmentId().value().equals(selectedId))) {
            Notifications.info("This investment is no longer open. Refresh and try again.");
            onSaved.run();
            return;
        }
        moneyDialog(withdrawal, selectedId, onSaved, investments).open();
    }

    Dialog moneyDialog(boolean withdrawal, UUID selectedId, Runnable onSaved, List<Investment> investments) {
        Dialog dialog = dialog(withdrawal ? "Withdraw money" : "Add money");
        ComboBox<Investment> investment = new ComboBox<>(Ui.translate("Investment"));
        investment.setItems(investments);
        investment.setItemLabelGenerator(item -> item.investorName().value() + " · "
                + item.investAmount().currency().getCurrencyCode());
        investments.stream().filter(item -> item.investmentId().value().equals(selectedId)).findFirst()
                .ifPresent(investment::setValue);
        TextField amount = new TextField(Ui.translate("Amount"));
        Span error = errorMessage();
        investment.addValueChangeListener(event -> amount.setHelperText(event.getValue() == null ? ""
                : Ui.translate("Current balance: {0}", money.format(event.getValue().investAmount()))));
        dialog.add(Ui.text("dialog-intro", "This records a movement; it does not transfer funds."),
                Ui.div("form-stack", investment, amount, error));
        Button save = new Button(Ui.translate(withdrawal ? "Withdraw money" : "Add money"), event -> {
            try {
                Investment selected = investment.getValue();
                if (selected == null) {
                    throw new IllegalArgumentException("Please choose an open investment.");
                }
                Money value = parse(amount.getValue(), selected.investAmount().currency());
                if (withdrawal) {
                    service.withdraw(selected.investmentId().value(), value);
                } else {
                    service.increase(selected.investmentId().value(), value);
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                error.setText(Ui.translate(e.getMessage()));
                return;
            }
            dialog.close();
            Notifications.success(withdrawal ? "Withdrawal recorded." : "Money added.");
            onSaved.run();
        });
        footer(dialog, save);
        return dialog;
    }

    public void closeInvestment(UUID id, Runnable onSaved) {
        closeInvestmentDialog(id, onSaved).open();
    }

    Dialog closeInvestmentDialog(UUID id, Runnable onSaved) {
        Investment investment = service.investment(id)
                .orElseThrow(() -> new IllegalArgumentException("Investment not found"));
        Dialog dialog = dialog("Close investment");
        Span error = errorMessage();
        dialog.add(Ui.text("dialog-intro", "Closing records a withdrawal of "
                + money.format(investment.investAmount()) + ". It does not transfer funds."), error);
        Button close = new Button(Ui.translate("Close investment"), event -> {
            try {
                service.close(id, investment.investAmount());
            } catch (IllegalArgumentException | IllegalStateException e) {
                error.setText(Ui.translate(e.getMessage()));
                return;
            }
            dialog.close();
            Notifications.success("Investment closed.");
            onSaved.run();
        });
        footer(dialog, close);
        return dialog;
    }

    public void reopenInvestment(UUID id, Runnable onSaved) {
        confirmDialog("Reopen investment", "The investment opens again with a zero balance, and its investor "
                + "accounts can sign in again.", "Investment reopened.", () -> service.reopen(id), onSaved).open();
    }

    public void removeInvestment(UUID id, Runnable onRemoved) {
        confirmDialog("Remove investment", "This permanently deletes the investment with its money and profit "
                + "history, and the investor accounts no other investment uses.", "Investment removed.",
                () -> service.remove(id), onRemoved).open();
    }

    private Dialog confirmDialog(String title, String intro, String success, Runnable action, Runnable onDone) {
        Dialog dialog = dialog(title);
        Span error = errorMessage();
        dialog.add(Ui.text("dialog-intro", intro), error);
        Button confirm = new Button(Ui.translate(title), event -> {
            try {
                action.run();
            } catch (IllegalArgumentException | IllegalStateException e) {
                error.setText(Ui.translate(e.getMessage()));
                return;
            } catch (AccessDeniedException e) {
                error.setText("You don't have permission to do this.");
                return;
            }
            dialog.close();
            Notifications.success(success);
            onDone.run();
        });
        footer(dialog, confirm);
        return dialog;
    }

    public void profit(UUID id, Runnable onSaved) {
        profitDialog(id, onSaved).open();
    }

    Dialog profitDialog(UUID id, Runnable onSaved) {
        Investment investment = service.investment(id)
                .orElseThrow(() -> new IllegalArgumentException("Investment not found"));
        Dialog dialog = dialog("Record profit");
        TextField amount = new TextField(Ui.translate("Business profit"));
        Span error = errorMessage();
        dialog.add(Ui.text("dialog-intro", "The investor's share is "
                        + investment.profitSharing().value().toPlainString()
                        + "%. This records the profit; it does not transfer funds."),
                Ui.div("form-stack", amount, error));
        Button save = new Button(Ui.translate("Record profit"), event -> {
            try {
                service.recordProfit(id, parse(amount.getValue(), investment.investAmount().currency()));
            } catch (IllegalArgumentException | IllegalStateException e) {
                error.setText(Ui.translate(e.getMessage()));
                return;
            }
            dialog.close();
            Notifications.success("Profit recorded.");
            onSaved.run();
        });
        footer(dialog, save);
        return dialog;
    }

    public void accounts(UUID id, Runnable onSaved) {
        accountsDialog(id, onSaved).open();
    }

    /** The signed-in investor's own account list. */
    void myAccounts(UUID id, Runnable onSaved) {
        myAccountsDialog(id, onSaved).open();
    }

    Dialog myAccountsDialog(UUID id, Runnable onSaved) {
        Supplier<Investment> mine = () -> service.myInvestments().stream()
                .filter(item -> item.investmentId().value().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Investment not found"));
        return accountListDialog("Anyone signing in with these user names can see this investment.",
                () -> names(mine.get().userAccounts()),
                account -> !isEmailAccount(mine.get(), account),
                account -> service.linkMyAccount(id, account),
                account -> service.unlinkMyAccount(id, account),
                onSaved);
    }

    Dialog accountsDialog(UUID id, Runnable onSaved) {
        Supplier<Investment> current = () -> service.investment(id)
                .orElseThrow(() -> new IllegalArgumentException("Investment not found"));
        return accountListDialog(ACCOUNTS_INTRO,
                () -> names(current.get().userAccounts()),
                account -> !isEmailAccount(current.get(), account),
                account -> service.linkAccount(id, account),
                account -> service.unlinkAccount(id, account),
                onSaved);
    }

    private static boolean isEmailAccount(Investment investment, String account) {
        return investment.email() != null && account.equals(investment.email().value());
    }

    /** Manages the account names of an investment that is not saved yet. */
    Dialog pendingAccountsDialog(Set<UserAccountName> accounts, Runnable onChanged) {
        return accountListDialog(ACCOUNTS_INTRO,
                () -> names(accounts),
                account -> true,
                account -> Investment.addUserAccount(accounts, new UserAccountName(account)),
                account -> accounts.remove(new UserAccountName(account)),
                onChanged);
    }

    private Dialog accountListDialog(String intro, Supplier<List<String>> accounts, Predicate<String> removable,
                                     Consumer<String> link, Consumer<String> unlink, Runnable onChanged) {
        Dialog dialog = dialog("User accounts");
        TextField name = new TextField(Ui.translate("User account name"));
        name.setMaxLength(120);
        Span error = errorMessage();
        Div list = Ui.div("form-stack");
        Button add = new Button(Ui.translate("Add account"), event -> {
            try {
                link.accept(name.getValue());
            } catch (IllegalArgumentException | IllegalStateException e) {
                error.setText(Ui.translate(e.getMessage()));
                return;
            }
            name.clear();
            error.setText("");
            onChanged.run();
            renderAccounts(list, accounts, removable, unlink, error, onChanged);
        });
        dialog.add(Ui.text("dialog-intro", intro),
                Ui.div("form-stack", list, name, add, error));
        Button done = new Button(Ui.translate("Done"), event -> dialog.close());
        dialog.getFooter().add(done);
        renderAccounts(list, accounts, removable, unlink, error, onChanged);
        return dialog;
    }

    private void renderAccounts(Div list, Supplier<List<String>> accounts, Predicate<String> removable,
                                Consumer<String> unlink, Span error, Runnable onChanged) {
        list.removeAll();
        accounts.get().forEach(account -> {
            if (!removable.test(account)) {
                list.add(Ui.div("form-row", Ui.text("", account)));
                return;
            }
            Button remove = new Button(Ui.translate("Remove"), event -> {
                try {
                    unlink.accept(account);
                } catch (IllegalArgumentException | IllegalStateException e) {
                    error.setText(Ui.translate(e.getMessage()));
                    return;
                }
                error.setText("");
                onChanged.run();
                renderAccounts(list, accounts, removable, unlink, error, onChanged);
            });
            list.add(Ui.div("form-row", Ui.text("", account), remove));
        });
    }

    private static List<String> names(Set<UserAccountName> accounts) {
        return accounts.stream().map(UserAccountName::value).sorted().toList();
    }

    private Money parse(String text, Currency currency) {
        BigDecimal value = money.parse(text, Monetary.getCurrency(currency.getCurrencyCode()))
                .getNumber().numberValueExact(BigDecimal.class);
        return new Money(value, currency);
    }

    private static Dialog dialog(String title) {
        Dialog dialog = new Dialog();
        dialog.addClassName("app-dialog");
        dialog.setHeaderTitle(Ui.translate(title));
        return dialog;
    }

    private static Span errorMessage() {
        Span error = Ui.text("dialog-error", "");
        error.getElement().setAttribute("role", "alert");
        return error;
    }

    private static void footer(Dialog dialog, Button save) {
        save.addClassName("accent-button");
        dialog.getFooter().add(save, new Button(Ui.translate("Cancel"), event -> dialog.close()));
    }
}
