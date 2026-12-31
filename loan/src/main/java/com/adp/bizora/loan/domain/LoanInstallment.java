package com.adp.bizora.loan.domain;

import com.adp.bizora.shared.money.Money;

import java.time.LocalDate;
import java.util.Objects;

/** A scheduled installment and its current payment state. */
public record LoanInstallment(int number, LocalDate dueDate, Money amount, Money paidAmount) {

    public LoanInstallment {
        if (number <= 0) {
            throw new IllegalArgumentException("Installment number must be greater than zero");
        }
        Objects.requireNonNull(dueDate, "Installment due date is required");
        Objects.requireNonNull(amount, "Installment amount is required");
        Objects.requireNonNull(paidAmount, "Installment paid amount is required");
        if (amount.amount().signum() <= 0) {
            throw new IllegalArgumentException("Installment amount must be greater than zero");
        }
        if (!amount.currency().equals(paidAmount.currency())) {
            throw new IllegalArgumentException("Installment payment currency must match the amount currency");
        }
        if (paidAmount.amount().signum() < 0 || paidAmount.amount().compareTo(amount.amount()) > 0) {
            throw new IllegalArgumentException("Installment paid amount is outside its valid range");
        }
    }

    public Money remainingAmount() {
        return amount.subtract(paidAmount);
    }

    public Status status() {
        if (paidAmount.amount().signum() == 0) {
            return Status.UNPAID;
        }
        return remainingAmount().amount().signum() == 0 ? Status.PAID : Status.PARTIAL;
    }

    LoanInstallment applyPayment(Money payment) {
        return new LoanInstallment(number, dueDate, amount, paidAmount.add(payment));
    }

    public enum Status {
        UNPAID,
        PARTIAL,
        PAID
    }
}
