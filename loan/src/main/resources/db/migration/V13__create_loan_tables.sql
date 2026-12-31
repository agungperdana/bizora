CREATE TABLE bizora_loan (
    id UUID PRIMARY KEY,
    lender_name VARCHAR(120) NOT NULL,
    amount NUMERIC(38, 12) NOT NULL CHECK (amount > 0),
    currency VARCHAR(3) NOT NULL,
    interest_amount NUMERIC(38, 12) NOT NULL CHECK (interest_amount >= 0),
    interest_period VARCHAR(5) NOT NULL CHECK (interest_period IN ('DAY', 'WEEK', 'MONTH', 'YEAR')),
    borrowed_on DATE NOT NULL,
    due_date DATE CHECK (due_date > borrowed_on),
    version BIGINT NOT NULL
);

CREATE TABLE bizora_loan_installment (
    loan_id UUID NOT NULL REFERENCES bizora_loan(id),
    sequence INTEGER NOT NULL CHECK (sequence >= 0),
    due_date DATE NOT NULL,
    PRIMARY KEY (loan_id, sequence)
);

CREATE TABLE bizora_loan_payment (
    loan_id UUID NOT NULL REFERENCES bizora_loan(id),
    sequence INTEGER NOT NULL CHECK (sequence >= 0),
    amount NUMERIC(38, 12) NOT NULL CHECK (amount > 0),
    payment_date DATE NOT NULL,
    note VARCHAR(500),
    PRIMARY KEY (loan_id, sequence)
);
