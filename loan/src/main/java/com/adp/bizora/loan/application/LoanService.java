package com.adp.bizora.loan.application;

import com.adp.bizora.loan.domain.InterestTerms;
import com.adp.bizora.loan.domain.LenderName;
import com.adp.bizora.loan.domain.Loan;
import com.adp.bizora.loan.domain.LoanId;
import com.adp.bizora.loan.domain.LoanRepository;
import com.adp.bizora.shared.money.Money;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class LoanService {
    private final LoanRepository repository;

    public LoanService(LoanRepository repository) {
        this.repository = repository;
    }

    @RolesAllowed("LOAN_VIEW")
    public List<Loan> loans() {
        return repository.findAll();
    }

    @RolesAllowed("LOAN_VIEW")
    public Optional<Loan> loan(UUID id) {
        return repository.findById(new LoanId(id));
    }

    @Transactional
    @RolesAllowed("LOAN_CREATE")
    public Loan create(String lender, Money amount, InterestTerms terms, LocalDate borrowedOn,
                       LocalDate dueDate, List<LocalDate> installmentDueDates) {
        Loan loan = Loan.create(new LoanId(UUID.randomUUID()), new LenderName(lender), amount,
                installmentDueDates.size(), terms, borrowedOn, dueDate, installmentDueDates);
        requireStorable(amount.amount());
        requireStorable(terms.amount().amount());
        requireStorable(loan.scheduledTotal().amount());
        repository.add(loan);
        return loan;
    }

    @Transactional
    @RolesAllowed("LOAN_RECORD_PAYMENT")
    public void recordPayment(UUID id, Money amount, LocalDate date, String note) {
        requireStorable(amount.amount());
        Loan loan = repository.findForUpdate(new LoanId(id))
                .orElseThrow(() -> new IllegalArgumentException("Loan not found"));
        loan.recordPayment(amount, date, note);
        repository.save(loan);
    }

    private static void requireStorable(BigDecimal value) {
        try {
            if (value.setScale(12, RoundingMode.UNNECESSARY).precision() > 38) {
                throw new IllegalArgumentException("Value is too large");
            }
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Use at most 12 decimal places", e);
        }
    }
}
