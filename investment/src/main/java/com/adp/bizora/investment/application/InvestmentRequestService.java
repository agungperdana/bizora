package com.adp.bizora.investment.application;

import com.adp.bizora.investment.domain.Investment;
import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.investment.domain.InvestmentRepository;
import com.adp.bizora.investment.domain.InvestmentRequest;
import com.adp.bizora.investment.domain.InvestmentRequestRepository;
import com.adp.bizora.shared.money.Money;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Investors raise requests for their own investments; staff approve or reject them. */
@Service
@Transactional(readOnly = true)
public class InvestmentRequestService {

    /** A request together with the investment it is for. */
    public record Overview(InvestmentRequest request, Investment investment) {
    }

    private final InvestmentRequestRepository requests;
    private final InvestmentRepository investments;
    private final InvestmentService investmentService;
    private final CurrentAccount currentAccount;

    public InvestmentRequestService(InvestmentRequestRepository requests, InvestmentRepository investments,
                                    InvestmentService investmentService, CurrentAccount currentAccount) {
        this.requests = requests;
        this.investments = investments;
        this.investmentService = investmentService;
        this.currentAccount = currentAccount;
    }

    /** @param amount the money to add or withdraw, or {@code null} to ask for the investment to be closed */
    @Transactional
    @PermitAll
    public void submit(UUID investmentId, InvestmentRequest.Type type, Money amount) {
        requireMine(investmentId);
        // Locked so that two requests cannot both pass the check for a pending one.
        Investment investment = investments.findForUpdate(new InvestmentId(investmentId)).orElseThrow();
        if (investment.isClosed()) {
            throw new IllegalStateException("Investment is closed");
        }
        if (amount != null) {
            InvestmentService.requireStorable(amount.amount());
            if (!amount.currency().equals(investment.investAmount().currency())) {
                throw new IllegalArgumentException("Currencies must match");
            }
        }
        InvestmentRequest request = InvestmentRequest.create(UUID.randomUUID(), investment.investmentId(), type,
                amount, account(), Instant.now());
        if (type == InvestmentRequest.Type.WITHDRAW
                && investment.investAmount().subtract(amount).amount().signum() < 0) {
            throw new IllegalArgumentException("Amount exceeds the investment balance");
        }
        if (requests.findByInvestment(investment.investmentId()).stream()
                .anyMatch(other -> other.type() == type && other.status() == InvestmentRequest.Status.PENDING)) {
            throw new IllegalStateException("A request like this is already waiting for approval");
        }
        requests.add(request);
    }

    @PermitAll
    public List<InvestmentRequest> myRequests(UUID investmentId) {
        requireMine(investmentId);
        return requests.findByInvestment(new InvestmentId(investmentId));
    }

    @RolesAllowed("INVESTMENT_REQUEST_MANAGE")
    public List<Overview> requests() {
        Map<InvestmentId, Investment> byId = investments.findAll().stream()
                .collect(Collectors.toMap(Investment::investmentId, Function.identity()));
        return requests.findAll().stream()
                .map(request -> new Overview(request, byId.get(request.investmentId()))).toList();
    }

    @RolesAllowed("INVESTMENT_REQUEST_MANAGE")
    public long pendingCount() {
        return requests.countPending();
    }

    /** Carries out the request. This also needs the permission for the action itself. */
    @Transactional
    @RolesAllowed("INVESTMENT_REQUEST_MANAGE")
    public void approve(UUID requestId) {
        InvestmentRequest request = pending(requestId);
        request.approve(account(), Instant.now());
        UUID investmentId = request.investmentId().value();
        switch (request.type()) {
            case ADD_MONEY -> investmentService.increase(investmentId, request.amount());
            case WITHDRAW -> investmentService.withdrawAndCloseIfEmpty(investmentId, request.amount());
            case CLOSE -> investmentService.close(investmentId,
                    investments.findById(request.investmentId()).orElseThrow().investAmount());
        }
        requests.save(request);
    }

    @Transactional
    @RolesAllowed("INVESTMENT_REQUEST_MANAGE")
    public void reject(UUID requestId, String reason) {
        InvestmentRequest request = pending(requestId);
        request.reject(account(), reason, Instant.now());
        requests.save(request);
    }

    private InvestmentRequest pending(UUID requestId) {
        return requests.findForUpdate(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Request not found"));
    }

    private void requireMine(UUID investmentId) {
        if (investmentService.myInvestments().stream()
                .noneMatch(item -> item.investmentId().value().equals(investmentId))) {
            throw new IllegalArgumentException("Investment not found");
        }
    }

    private String account() {
        return currentAccount.accountName()
                .orElseThrow(() -> new IllegalStateException("Please sign in again"));
    }
}
