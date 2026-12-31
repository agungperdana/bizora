package com.adp.bizora.loan.domain;

import java.util.List;
import java.util.Optional;

public interface LoanRepository {
    List<Loan> findAll();

    Optional<Loan> findById(LoanId id);

    Optional<Loan> findForUpdate(LoanId id);

    void add(Loan loan);

    void save(Loan loan);
}
