package com.adp.bizora.investment.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvestmentRequestRepository {

    /** All requests, newest first. */
    List<InvestmentRequest> findAll();

    /** The requests for one investment, newest first. */
    List<InvestmentRequest> findByInvestment(InvestmentId investmentId);

    Optional<InvestmentRequest> findForUpdate(UUID id);

    long countPending();

    void add(InvestmentRequest request);

    void save(InvestmentRequest request);
}
