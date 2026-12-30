package com.adp.bizora.investment.infrastructure.persistence;

import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.investment.domain.InvestmentRequest;
import com.adp.bizora.shared.money.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.UUID;

@Entity
@Table(name = "bizora_investment_request")
class InvestmentRequestRecord {
    @Id
    private UUID id;
    @Column(name = "investment_id", nullable = false)
    private UUID investmentId;
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private InvestmentRequest.Type type;
    @Column(precision = 38, scale = 12)
    private BigDecimal amount;
    @Column(length = 3)
    private String currency;
    @Column(name = "requested_by", nullable = false, length = 120)
    private String requestedBy;
    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvestmentRequest.Status status;
    @Column(name = "decided_by", length = 120)
    private String decidedBy;
    @Column(name = "decided_at")
    private Instant decidedAt;
    @Column(length = 500)
    private String note;
    @Version
    @Column(nullable = false)
    private long version;

    protected InvestmentRequestRecord() {
    }

    InvestmentRequestRecord(InvestmentRequest request) {
        id = request.id();
        investmentId = request.investmentId().value();
        type = request.type();
        if (request.amount() != null) {
            amount = request.amount().amount();
            currency = request.amount().currency().getCurrencyCode();
        }
        requestedBy = request.requestedBy();
        requestedAt = request.requestedAt();
        update(request);
    }

    InvestmentRequest toDomain() {
        return InvestmentRequest.restore(id, new InvestmentId(investmentId), type,
                amount == null ? null : new Money(amount, Currency.getInstance(currency)), requestedBy, requestedAt,
                status, decidedBy, decidedAt, note);
    }

    void update(InvestmentRequest request) {
        status = request.status();
        decidedBy = request.decidedBy();
        decidedAt = request.decidedAt();
        note = request.note();
    }
}
