-- The check on the movement type has no portable name, so the table is rebuilt to allow REOPENING.
CREATE TABLE bizora_investment_movement_v9 (
    investment_id UUID NOT NULL REFERENCES bizora_investment(id),
    sequence INTEGER NOT NULL,
    type VARCHAR(24) NOT NULL
        CHECK (type IN ('OPENING', 'INCREASE', 'WITHDRAWAL', 'CLOSING_WITHDRAWAL', 'REOPENING')),
    amount NUMERIC(38, 12) NOT NULL CHECK (amount >= 0),
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (investment_id, sequence)
);

INSERT INTO bizora_investment_movement_v9 (investment_id, sequence, type, amount, occurred_at)
SELECT investment_id, sequence, type, amount, occurred_at FROM bizora_investment_movement;

DROP TABLE bizora_investment_movement;

ALTER TABLE bizora_investment_movement_v9 RENAME TO bizora_investment_movement;
