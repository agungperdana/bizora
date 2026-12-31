package com.adp.bizora.loan.infrastructure.persistence;

import com.adp.bizora.loan.domain.InterestTerms;
import com.adp.bizora.loan.domain.LenderName;
import com.adp.bizora.loan.domain.Loan;
import com.adp.bizora.loan.domain.LoanId;
import com.adp.bizora.loan.domain.LoanInstallment;
import com.adp.bizora.loan.domain.LoanPayment;
import com.adp.bizora.shared.money.Money;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "bizora_loan")
class LoanRecord {
    @Id
    private UUID id;
    @Column(name = "lender_name", nullable = false, length = 120)
    private String lenderName;
    @Column(nullable = false, precision = 38, scale = 12)
    private BigDecimal amount;
    @Column(nullable = false, length = 3)
    private String currency;
    @Column(name = "interest_amount", nullable = false, precision = 38, scale = 12)
    private BigDecimal interestAmount;
    @Enumerated(EnumType.STRING)
    @Column(name = "interest_period", nullable = false, length = 5)
    private InterestTerms.Period interestPeriod;
    @Column(name = "borrowed_on", nullable = false)
    private LocalDate borrowedOn;
    @Column(name = "due_date")
    private LocalDate dueDate;
    @Version
    @Column(nullable = false)
    private long version;

    @ElementCollection
    @CollectionTable(name = "bizora_loan_installment", joinColumns = @JoinColumn(name = "loan_id"))
    @OrderColumn(name = "sequence")
    @Column(name = "due_date", nullable = false)
    private List<LocalDate> installmentDueDates = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "bizora_loan_payment", joinColumns = @JoinColumn(name = "loan_id"))
    @OrderColumn(name = "sequence")
    private List<PaymentRow> payments = new ArrayList<>();

    protected LoanRecord() {
    }

    LoanRecord(Loan loan) {
        id = loan.loanId().value();
        lenderName = loan.lenderName().value();
        amount = loan.amount().amount();
        currency = loan.amount().currency().getCurrencyCode();
        interestAmount = loan.interestAmount().amount();
        interestPeriod = loan.interestPeriod();
        borrowedOn = loan.borrowedOn();
        dueDate = loan.dueDate();
        installmentDueDates.addAll(loan.installmentHistory().stream().map(LoanInstallment::dueDate).toList());
        update(loan);
    }

    Loan toDomain() {
        Currency unit = Currency.getInstance(currency);
        // Scheduled amounts and payment statuses are derived from the immutable terms and actual payments.
        return Loan.restore(new LoanId(id), new LenderName(lenderName), new Money(amount, unit),
                installmentDueDates.size(), new InterestTerms(new Money(interestAmount, unit), interestPeriod),
                borrowedOn, dueDate, installmentDueDates,
                payments.stream().map(row -> new LoanPayment(new Money(row.amount, unit), row.date, row.note))
                        .toList());
    }

    void update(Loan loan) {
        List<LoanPayment> history = loan.paymentHistory();
        if (history.size() < payments.size()) {
            throw new IllegalStateException("Loan payment history cannot be removed");
        }
        for (int index = payments.size(); index < history.size(); index++) {
            payments.add(new PaymentRow(history.get(index)));
        }
    }

    @Embeddable
    public static class PaymentRow {
        @Column(nullable = false, precision = 38, scale = 12)
        private BigDecimal amount;
        @Column(name = "payment_date", nullable = false)
        private LocalDate date;
        @Column(length = 500)
        private String note;

        protected PaymentRow() {
        }

        PaymentRow(LoanPayment payment) {
            amount = payment.amount().amount();
            date = payment.date();
            note = payment.note();
        }
    }
}
