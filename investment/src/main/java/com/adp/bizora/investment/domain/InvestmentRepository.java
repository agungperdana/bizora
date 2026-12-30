package com.adp.bizora.investment.domain;

import java.util.List;
import java.util.Optional;

/**
 * Stores investments. Implementations take part in the caller's transaction.
 */
public interface InvestmentRepository {

    /** All investments, ordered by investor name. */
    List<Investment> findAll();

    Optional<Investment> findById(InvestmentId id);

    /** Like {@link #findById}, but blocks other updates of the investment until the transaction ends. */
    Optional<Investment> findForUpdate(InvestmentId id);

    boolean existsByInvestorId(InvestorId investorId);

    boolean existsByEmail(EmailAddress email);

    void add(Investment investment);

    /** Stores the changes made to an investment that was added before. */
    void save(Investment investment);

    /** Deletes an investment together with its history. */
    void remove(InvestmentId id);
}
