package com.adp.bizora.loan.domain;

import com.adp.bizora.shared.money.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** A company's debt, its payment plan, and the payments recorded against it. */
public final class Loan {

    private final LoanId loanId;
    private final LenderName lenderName;
    private final Money amount;
    private final int installmentCount;
    private final InterestTerms interestTerms;
    private final Money installmentAmount;
    private final Money finalInstallmentAmount;
    private final LocalDate borrowedOn;
    private final LocalDate dueDate;
    private final List<LoanInstallment> installmentHistory;
    private final List<LoanPayment> paymentHistory = new ArrayList<>();
    private final Money scheduledInterestAmount;

    private Loan(LoanId loanId, LenderName lenderName, Money amount, int installmentCount,
                 InterestTerms interestTerms, LocalDate borrowedOn, LocalDate dueDate,
                 List<LocalDate> installmentDueDates) {
        this.loanId = Objects.requireNonNull(loanId, "Loan id is required");
        this.lenderName = Objects.requireNonNull(lenderName, "Lender name is required");
        this.amount = positive(amount, "Loan amount");
        if (installmentCount < 0) {
            throw new IllegalArgumentException("Installment count cannot be negative");
        }
        this.installmentCount = installmentCount;
        this.interestTerms = Objects.requireNonNull(interestTerms, "Interest terms are required");
        if (!amount.currency().equals(interestTerms.amount().currency())) {
            throw new IllegalArgumentException("Interest currency must match the loan currency");
        }
        this.borrowedOn = Objects.requireNonNull(borrowedOn, "Borrowed date is required");
        Objects.requireNonNull(installmentDueDates, "Installment due dates are required");

        if (installmentCount == 0) {
            if (dueDate == null || !installmentDueDates.isEmpty()) {
                throw new IllegalArgumentException("A bullet loan requires one loan due date and no installments");
            }
            requireAfterBorrowedDate(dueDate, "Due date");
            this.dueDate = dueDate;
            long periods = periodsUntilDue(borrowedOn, dueDate, interestTerms.period());
            this.scheduledInterestAmount = multiply(interestTerms.amount(), periods);
            this.installmentAmount = null;
            this.finalInstallmentAmount = null;
            this.installmentHistory = List.of();
        } else {
            if (dueDate != null) {
                throw new IllegalArgumentException("Use installment due dates for an installment loan");
            }
            if (installmentDueDates.size() != installmentCount) {
                throw new IllegalArgumentException("Installment due date count must match installment count");
            }
            validateInstallmentDueDates(installmentDueDates);
            this.dueDate = null;
            this.scheduledInterestAmount = multiply(interestTerms.amount(), installmentCount);
            Money scheduledTotal = amount.add(scheduledInterestAmount);
            int fractionDigits = Math.max(0, amount.currency().getDefaultFractionDigits());
            BigDecimal regularAmount = scheduledTotal.amount()
                    .divide(BigDecimal.valueOf(installmentCount), fractionDigits, RoundingMode.HALF_UP);
            BigDecimal lastAmount = scheduledTotal.amount().subtract(regularAmount
                    .multiply(BigDecimal.valueOf(installmentCount - 1L)));
            if (lastAmount.signum() < 0) {
                regularAmount = scheduledTotal.amount()
                        .divide(BigDecimal.valueOf(installmentCount), fractionDigits, RoundingMode.DOWN);
                lastAmount = scheduledTotal.amount().subtract(regularAmount
                        .multiply(BigDecimal.valueOf(installmentCount - 1L)));
            }
            if (regularAmount.signum() <= 0 || lastAmount.signum() <= 0) {
                throw new IllegalArgumentException(
                        "Loan total is too small to create positive installments at currency precision");
            }
            this.installmentAmount = new Money(regularAmount, amount.currency());
            this.finalInstallmentAmount = new Money(lastAmount, amount.currency());
            List<LoanInstallment> installments = new ArrayList<>(installmentCount);
            for (int index = 0; index < installmentCount; index++) {
                Money dueAmount = index == installmentCount - 1
                        ? finalInstallmentAmount : installmentAmount;
                installments.add(new LoanInstallment(index + 1, installmentDueDates.get(index), dueAmount,
                        Money.zero(amount.currency())));
            }
            this.installmentHistory = installments;
        }
    }

    /**
     * Creates an installment loan using the supplied due date for each installment.
     * A count of zero creates a bullet loan and uses {@code dueDate} for the full amount.
     */
    public static Loan create(LoanId loanId, LenderName lenderName, Money amount, int installmentCount,
                              InterestTerms interestTerms, LocalDate borrowedOn, LocalDate dueDate,
                              List<LocalDate> installmentDueDates) {
        return new Loan(loanId, lenderName, amount, installmentCount, interestTerms, borrowedOn, dueDate,
                installmentDueDates);
    }

    public static Loan restore(LoanId loanId, LenderName lenderName, Money amount, int installmentCount,
                               InterestTerms interestTerms, LocalDate borrowedOn, LocalDate dueDate,
                               List<LocalDate> installmentDueDates, List<LoanPayment> payments) {
        Loan loan = create(loanId, lenderName, amount, installmentCount, interestTerms, borrowedOn, dueDate,
                installmentDueDates);
        Objects.requireNonNull(payments, "Payment history is required")
                .forEach(payment -> loan.recordPayment(payment.amount(), payment.date(), payment.note()));
        return loan;
    }

    public LoanId loanId() {
        return loanId;
    }

    public LenderName lenderName() {
        return lenderName;
    }

    /** Original principal borrowed. */
    public Money amount() {
        return amount;
    }

    /** Zero indicates a bullet loan due in full on {@link #dueDate()}. */
    public int installmentCount() {
        return installmentCount;
    }

    /** The regular installment amount, absent for a bullet loan. */
    public Optional<Money> installmentAmount() {
        return Optional.ofNullable(installmentAmount);
    }

    /** The adjusted final installment, absent for a bullet loan. */
    public Optional<Money> finalInstallmentAmount() {
        return Optional.ofNullable(finalInstallmentAmount);
    }

    public InterestTerms interestTerms() {
        return interestTerms;
    }

    public Money interestAmount() {
        return interestTerms.amount();
    }

    public InterestTerms.Period interestPeriod() {
        return interestTerms.period();
    }

    public LocalDate borrowedOn() {
        return borrowedOn;
    }

    /** The loan-level due date is set only when the full amount is due as one bullet payment. */
    public LocalDate dueDate() {
        return dueDate;
    }

    /** Scheduled installments with their current paid amounts and statuses. */
    public List<LoanInstallment> installmentHistory() {
        return List.copyOf(installmentHistory);
    }

    /** Actual payments in the order recorded. */
    public List<LoanPayment> paymentHistory() {
        return List.copyOf(paymentHistory);
    }

    /** Total interest included in the payment plan. */
    public Money scheduledInterestAmount() {
        return scheduledInterestAmount;
    }

    /** The total amount due over the life of the loan, including scheduled interest. */
    public Money scheduledTotal() {
        return amount.add(scheduledInterestAmount);
    }

    public Money outstandingBalance() {
        return paymentHistory.stream().map(LoanPayment::amount)
                .reduce(scheduledTotal(), Money::subtract);
    }

    public boolean isPaidOff() {
        return outstandingBalance().amount().signum() == 0;
    }

    public void recordPayment(Money payment, LocalDate date, String note) {
        Objects.requireNonNull(date, "Payment date is required");
        if (date.isBefore(borrowedOn)) {
            throw new IllegalArgumentException("Payment date cannot be before the borrowed date");
        }
        if (isPaidOff()) {
            throw new IllegalStateException("Loan is already paid off");
        }
        Money positivePayment = positive(payment, "Payment amount");
        if (!amount.currency().equals(positivePayment.currency())) {
            throw new IllegalArgumentException("Payment currency must match the loan currency");
        }
        if (positivePayment.amount().compareTo(outstandingBalance().amount()) > 0) {
            throw new IllegalArgumentException("Payment exceeds the outstanding balance");
        }
        LoanPayment loanPayment = new LoanPayment(positivePayment, date, note);
        applyToInstallments(positivePayment);
        paymentHistory.add(loanPayment);
    }

    private void applyToInstallments(Money payment) {
        Money remainingPayment = payment;
        for (int index = 0; index < installmentHistory.size() && remainingPayment.amount().signum() > 0; index++) {
            LoanInstallment installment = installmentHistory.get(index);
            Money due = installment.remainingAmount();
            if (due.amount().signum() == 0) {
                continue;
            }
            BigDecimal appliedAmount = remainingPayment.amount().min(due.amount());
            Money applied = new Money(appliedAmount, amount.currency());
            installmentHistory.set(index, installment.applyPayment(applied));
            remainingPayment = remainingPayment.subtract(applied);
        }
    }

    private void validateInstallmentDueDates(List<LocalDate> dates) {
        LocalDate previous = borrowedOn;
        for (LocalDate date : dates) {
            Objects.requireNonNull(date, "Installment due date is required");
            if (!date.isAfter(previous)) {
                throw new IllegalArgumentException("Installment due dates must be after the previous date");
            }
            previous = date;
        }
    }

    private void requireAfterBorrowedDate(LocalDate date, String label) {
        if (!date.isAfter(borrowedOn)) {
            throw new IllegalArgumentException(label + " must be after the borrowed date");
        }
    }

    private static long periodsUntilDue(LocalDate start, LocalDate due, InterestTerms.Period period) {
        return switch (period) {
            case DAY -> ChronoUnit.DAYS.between(start, due);
            case WEEK -> roundUp(ChronoUnit.DAYS.between(start, due), 7);
            case MONTH -> roundUpMonths(start, due);
            case YEAR -> roundUpYears(start, due);
        };
    }

    private static long roundUp(long duration, long periodLength) {
        return (duration + periodLength - 1) / periodLength;
    }

    private static long roundUpMonths(LocalDate start, LocalDate due) {
        long fullMonths = ChronoUnit.MONTHS.between(start, due);
        return start.plusMonths(fullMonths).isBefore(due) ? fullMonths + 1 : fullMonths;
    }

    private static long roundUpYears(LocalDate start, LocalDate due) {
        long fullYears = ChronoUnit.YEARS.between(start, due);
        return start.plusYears(fullYears).isBefore(due) ? fullYears + 1 : fullYears;
    }

    private static Money multiply(Money value, long multiplier) {
        return new Money(value.amount().multiply(BigDecimal.valueOf(multiplier)), value.currency());
    }

    private static Money positive(Money value, String label) {
        Objects.requireNonNull(value, label + " is required");
        if (value.amount().signum() <= 0) {
            throw new IllegalArgumentException(label + " must be greater than zero");
        }
        return value;
    }
}
