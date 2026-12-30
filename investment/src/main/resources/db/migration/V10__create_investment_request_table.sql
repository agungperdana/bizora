CREATE TABLE bizora_investment_request (
    id UUID PRIMARY KEY,
    investment_id UUID NOT NULL REFERENCES bizora_investment(id) ON DELETE CASCADE,
    type VARCHAR(20) NOT NULL CHECK (type IN ('ADD_MONEY', 'WITHDRAW', 'CLOSE')),
    amount NUMERIC(38, 12),
    currency VARCHAR(3),
    requested_by VARCHAR(120) NOT NULL,
    requested_at TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    decided_by VARCHAR(120),
    decided_at TIMESTAMP WITH TIME ZONE,
    note VARCHAR(500),
    version BIGINT NOT NULL
);

CREATE INDEX bizora_investment_request_investment ON bizora_investment_request (investment_id);
