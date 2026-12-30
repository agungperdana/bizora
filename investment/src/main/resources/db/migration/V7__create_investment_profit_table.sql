CREATE TABLE bizora_investment_profit (
    investment_id UUID NOT NULL REFERENCES bizora_investment(id),
    sequence INTEGER NOT NULL,
    business_profit NUMERIC(38, 12) NOT NULL CHECK (business_profit > 0),
    investor_share NUMERIC(38, 12) NOT NULL CHECK (investor_share >= 0),
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (investment_id, sequence)
);
