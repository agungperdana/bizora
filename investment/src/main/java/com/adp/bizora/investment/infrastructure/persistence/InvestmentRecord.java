package com.adp.bizora.investment.infrastructure.persistence;

import com.adp.bizora.investment.domain.EmailAddress;
import com.adp.bizora.investment.domain.InvestStart;
import com.adp.bizora.investment.domain.Investment;
import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.investment.domain.InvestmentMovement;
import com.adp.bizora.investment.domain.InvestorId;
import com.adp.bizora.investment.domain.InvestorName;
import com.adp.bizora.investment.domain.PhoneNumber;
import com.adp.bizora.investment.domain.ProfitRecord;
import com.adp.bizora.investment.domain.ProfitSharing;
import com.adp.bizora.investment.domain.UserAccountName;
import com.adp.bizora.shared.money.Money;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Currency;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@Table(name = "bizora_investment")
class InvestmentRecord {
    @Id
    private UUID id;
    @Column(name = "investor_id", nullable = false, unique = true, length = 50)
    private String investorId;
    @Column(name = "investor_name", nullable = false, columnDefinition = "text")
    private String investorName;
    @Column(unique = true, columnDefinition = "text")
    private String email;
    @Column(columnDefinition = "text")
    private String phone;
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;
    @Column(name = "profit_sharing", nullable = false, precision = 38, scale = 12)
    private BigDecimal profitSharing;
    @Column(nullable = false, length = 3)
    private String currency;
    @Version
    @Column(nullable = false)
    private long version;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "bizora_investment_movement", joinColumns = @JoinColumn(name = "investment_id"))
    @OrderColumn(name = "sequence")
    private List<MovementRecord> movements = new ArrayList<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "bizora_investment_user_account", joinColumns = @JoinColumn(name = "investment_id"))
    @Column(name = "account_name", nullable = false, length = 120)
    private Set<String> accounts = new HashSet<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "bizora_investment_profit", joinColumns = @JoinColumn(name = "investment_id"))
    @OrderColumn(name = "sequence")
    private List<ProfitRow> profits = new ArrayList<>();

    protected InvestmentRecord() {
    }

    InvestmentRecord(Investment investment) {
        id = investment.investmentId().value();
        investorId = investment.investorId().value();
        investorName = investment.investorName().value();
        email = investment.email() == null ? null : investment.email().value();
        phone = investment.phone() == null ? null : investment.phone().value();
        startDate = investment.investStart().value();
        profitSharing = investment.profitSharing().value();
        currency = investment.investAmount().currency().getCurrencyCode();
        update(investment);
    }

    Investment toDomain() {
        Currency unit = Currency.getInstance(currency);
        List<InvestmentMovement> history = movements.stream()
                .map(movement -> new InvestmentMovement(movement.type, new Money(movement.amount, unit),
                        movement.occurredAt))
                .toList();
        return Investment.restore(new InvestmentId(id), new InvestorId(investorId), new InvestorName(investorName),
                email == null ? null : new EmailAddress(email), phone == null ? null : new PhoneNumber(phone),
                new InvestStart(startDate), new ProfitSharing(profitSharing), history,
                accounts.stream().map(UserAccountName::new).collect(Collectors.toSet()),
                profits.stream().map(row -> new ProfitRecord(new Money(row.businessProfit, unit),
                        new Money(row.investorShare, unit), row.occurredAt)).toList());
    }

    void update(Investment investment) {
        List<InvestmentMovement> history = investment.history();
        if (history.size() < movements.size()) {
            throw new IllegalStateException("Investment history cannot be removed");
        }
        for (int i = movements.size(); i < history.size(); i++) {
            movements.add(new MovementRecord(history.get(i)));
        }
        Set<String> desired = investment.userAccounts().stream().map(UserAccountName::value)
                .collect(Collectors.toSet());
        accounts.retainAll(desired);
        accounts.addAll(desired);
        List<ProfitRecord> recorded = investment.profits();
        for (int i = profits.size(); i < recorded.size(); i++) {
            profits.add(new ProfitRow(recorded.get(i)));
        }
    }

    @Embeddable
    public static class ProfitRow {
        @Column(name = "business_profit", nullable = false, precision = 38, scale = 12)
        private BigDecimal businessProfit;
        @Column(name = "investor_share", nullable = false, precision = 38, scale = 12)
        private BigDecimal investorShare;
        @Column(name = "occurred_at", nullable = false)
        private Instant occurredAt;

        protected ProfitRow() {
        }

        ProfitRow(ProfitRecord profit) {
            businessProfit = profit.businessProfit().amount();
            investorShare = profit.investorShare().amount();
            occurredAt = profit.occurredAt();
        }
    }

    @Embeddable
    public static class MovementRecord {
        @Enumerated(EnumType.STRING)
        @Column(name = "type", nullable = false, length = 24)
        private InvestmentMovement.Type type;
        @Column(nullable = false, precision = 38, scale = 12)
        private BigDecimal amount;
        @Column(name = "occurred_at", nullable = false)
        private Instant occurredAt;

        protected MovementRecord() {
        }

        MovementRecord(InvestmentMovement movement) {
            type = movement.type();
            amount = movement.amount().amount();
            occurredAt = movement.occurredAt();
        }
    }
}
