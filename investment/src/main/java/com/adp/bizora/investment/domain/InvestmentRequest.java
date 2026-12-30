package com.adp.bizora.investment.domain;

import com.adp.bizora.shared.money.Money;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Something an investor asks staff to do with an investment. It changes nothing until approved. */
public final class InvestmentRequest {

    public enum Type {
        ADD_MONEY, WITHDRAW, CLOSE
    }

    public enum Status {
        PENDING, APPROVED, REJECTED
    }

    private final UUID id;
    private final InvestmentId investmentId;
    private final Type type;
    private final Money amount;
    private final String requestedBy;
    private final Instant requestedAt;
    private Status status;
    private String decidedBy;
    private Instant decidedAt;
    private String note;

    private InvestmentRequest(UUID id, InvestmentId investmentId, Type type, Money amount, String requestedBy,
                              Instant requestedAt) {
        this.id = Objects.requireNonNull(id, "Request id is required");
        this.investmentId = Objects.requireNonNull(investmentId, "Investment id is required");
        this.type = Objects.requireNonNull(type, "Request type is required");
        this.requestedBy = Objects.requireNonNull(requestedBy, "Requester is required");
        this.requestedAt = Objects.requireNonNull(requestedAt, "Request time is required");
        if (type == Type.CLOSE ? amount != null : amount == null || amount.amount().signum() <= 0) {
            throw new IllegalArgumentException(type == Type.CLOSE
                    ? "A closing request has no amount" : "Amount must be greater than zero");
        }
        this.amount = amount;
        this.status = Status.PENDING;
    }

    public static InvestmentRequest create(UUID id, InvestmentId investmentId, Type type, Money amount,
                                           String requestedBy, Instant requestedAt) {
        return new InvestmentRequest(id, investmentId, type, amount, requestedBy, requestedAt);
    }

    public static InvestmentRequest restore(UUID id, InvestmentId investmentId, Type type, Money amount,
                                            String requestedBy, Instant requestedAt, Status status,
                                            String decidedBy, Instant decidedAt, String note) {
        InvestmentRequest request = new InvestmentRequest(id, investmentId, type, amount, requestedBy, requestedAt);
        request.status = status;
        request.decidedBy = decidedBy;
        request.decidedAt = decidedAt;
        request.note = note;
        return request;
    }

    public void approve(String by, Instant occurredAt) {
        decide(Status.APPROVED, by, occurredAt, null);
    }

    public void reject(String by, String reason, Instant occurredAt) {
        String text = reason == null || reason.isBlank() ? null : reason.strip();
        if (text != null && text.length() > 500) {
            throw new IllegalArgumentException("The reason must be at most 500 characters");
        }
        decide(Status.REJECTED, by, occurredAt, text);
    }

    private void decide(Status decision, String by, Instant occurredAt, String reason) {
        if (status != Status.PENDING) {
            throw new IllegalStateException("The request was already decided");
        }
        decidedBy = Objects.requireNonNull(by, "Decider is required");
        decidedAt = Objects.requireNonNull(occurredAt, "Decision time is required");
        note = reason;
        status = decision;
    }

    public UUID id() {
        return id;
    }

    public InvestmentId investmentId() {
        return investmentId;
    }

    public Type type() {
        return type;
    }

    /** {@code null} for a closing request. */
    public Money amount() {
        return amount;
    }

    public String requestedBy() {
        return requestedBy;
    }

    public Instant requestedAt() {
        return requestedAt;
    }

    public Status status() {
        return status;
    }

    public String decidedBy() {
        return decidedBy;
    }

    public Instant decidedAt() {
        return decidedAt;
    }

    public String note() {
        return note;
    }
}
