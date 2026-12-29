package com.adp.bizora.investment.domain;

import java.util.List;
import java.util.Optional;

/**
 * Stores and finds investments. The domain defines what it needs; the infrastructure layer implements it.
 */
public interface InvestmentRepository {

    /** Stores a new investment. Changes to an investment that was found are saved automatically. */
    void add(Investment investment);

    Optional<Investment> find(InvestmentId id);

    /** Finds an investment and locks it until the transaction ends, so its balance can't change meanwhile. */
    Optional<Investment> findForUpdate(InvestmentId id);

    List<Investment> findAll();
}
