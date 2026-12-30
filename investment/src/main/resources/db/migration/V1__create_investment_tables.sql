CREATE TABLE bizora_investment (
    id UUID PRIMARY KEY,
    investor_id UUID NOT NULL UNIQUE,
    investor_name TEXT NOT NULL,
    email TEXT,
    phone TEXT,
    start_date DATE NOT NULL,
    profit_sharing NUMERIC(38, 12) NOT NULL CHECK (profit_sharing BETWEEN 0 AND 100),
    currency VARCHAR(3) NOT NULL,
    version BIGINT NOT NULL
);

CREATE TABLE bizora_investment_movement (
    investment_id UUID NOT NULL REFERENCES bizora_investment(id),
    sequence INTEGER NOT NULL,
    type VARCHAR(24) NOT NULL CHECK (type IN ('OPENING', 'INCREASE', 'WITHDRAWAL', 'CLOSING_WITHDRAWAL')),
    amount NUMERIC(38, 12) NOT NULL CHECK (amount >= 0),
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (investment_id, sequence)
);

CREATE TABLE bizora_investment_user_account (
    investment_id UUID NOT NULL REFERENCES bizora_investment(id),
    account_name VARCHAR(120) NOT NULL,
    PRIMARY KEY (investment_id, account_name)
);
