package com.adp.bizora.ui.loan;

import com.adp.bizora.loan.domain.Loan;
import com.adp.bizora.loan.domain.LoanInstallment;
import com.adp.bizora.shared.money.Money;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

final class LoanParts {
    private LoanParts() {
    }

    static LocalDate finalDueDate(Loan loan) {
        return loan.installmentCount() == 0 ? loan.dueDate() : loan.installmentHistory().getLast().dueDate();
    }

    static String status(Loan loan) {
        if (loan.isPaidOff()) {
            return "Paid off";
        }
        boolean overdue = loan.installmentCount() == 0 ? loan.dueDate().isBefore(LocalDate.now())
                : loan.installmentHistory().stream().anyMatch(installment ->
                        installment.dueDate().isBefore(LocalDate.now())
                                && installment.status() != LoanInstallment.Status.PAID);
        return overdue ? "Overdue" : "Active";
    }

    static String period(com.adp.bizora.loan.domain.InterestTerms.Period period) {
        return switch (period) {
            case DAY -> "Per day";
            case WEEK -> "Per week";
            case MONTH -> "Per month";
            case YEAR -> "Per year";
        };
    }

    static Component[] summary(List<Loan> loans, MoneyFormat money) {
        long active = loans.stream().filter(loan -> !loan.isPaidOff()).count();
        List<Div> overview = new ArrayList<>();
        overview.add(Ui.property("Active loans", String.valueOf(active)));
        overview.add(Ui.property("Paid off", String.valueOf(loans.size() - active)));
        overview.add(Ui.property("Overdue", String.valueOf(loans.stream()
                .filter(loan -> status(loan).equals("Overdue")).count())));
        Map<Currency, Money> balances = loans.stream().collect(Collectors.toMap(
                loan -> loan.amount().currency(), Loan::outstandingBalance, Money::add));
        balances.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(Currency::getCurrencyCode)))
                .forEach(entry -> overview.add(Ui.property(
                        Ui.translate("Outstanding · {0}", entry.getKey().getCurrencyCode()),
                        money.formatExact(entry.getValue()))));
        return new Component[]{
                Ui.detailsHeader(Ui.folder(FluentIcon.MONEY_OUT), "Loans", Ui.translate("{0} loans", loans.size())),
                Ui.properties("Overview", overview.toArray(Div[]::new)),
                Ui.text("details-hint", "Select a loan to see its details.")};
    }

    static Component[] details(Loan loan, MoneyFormat money) {
        List<Component> details = new ArrayList<>();
        details.add(Ui.detailsHeader(Ui.folder(FluentIcon.MONEY_OUT), loan.lenderName().value(),
                loan.loanId().value().toString()));
        details.add(Ui.properties("Loan details",
                Ui.property("Lender", loan.lenderName().value()),
                Ui.property("Principal amount", money.formatExact(loan.amount())),
                Ui.property("Interest amount", money.formatExact(loan.interestAmount())
                        + " · " + Ui.translate(period(loan.interestPeriod()))),
                Ui.property("Total planned interest", money.formatExact(loan.scheduledInterestAmount())),
                Ui.property("Total payable", money.formatExact(loan.scheduledTotal())),
                Ui.property("Outstanding balance", money.formatExact(loan.outstandingBalance())),
                Ui.property("Borrowed on", money.date(loan.borrowedOn())),
                Ui.property("Due date", money.date(finalDueDate(loan))),
                Ui.property("Payment plan", loan.installmentCount() == 0 ? Ui.translate("Single payment")
                        : Ui.translate("{0} installments", loan.installmentCount())),
                Ui.property("Status", status(loan))));
        Div[] installments = loan.installmentHistory().stream().map(installment -> Ui.property(
                Ui.translate("Installment {0} · {1}", installment.number(), money.date(installment.dueDate())),
                Ui.translate("{0} · Paid: {1} · Remaining: {2} · {3}", money.formatExact(installment.amount()),
                        money.formatExact(installment.paidAmount()), money.formatExact(installment.remainingAmount()),
                        Ui.translate(switch (installment.status()) {
                            case UNPAID -> "Unpaid";
                            case PARTIAL -> "Partially paid";
                            case PAID -> "Paid";
                        })))).toArray(Div[]::new);
        if (installments.length > 0) {
            details.add(Ui.properties("Installment history", installments));
        }
        details.add(Ui.properties("Payment history", loan.paymentHistory().stream().map(payment ->
                Ui.property(money.date(payment.date()), money.formatExact(payment.amount())
                        + (payment.note() == null ? "" : " · " + payment.note()))).toArray(Div[]::new)));
        if (loan.paymentHistory().isEmpty()) {
            details.add(Ui.text("details-hint", "No payments recorded."));
        }
        return details.toArray(Component[]::new);
    }
}
