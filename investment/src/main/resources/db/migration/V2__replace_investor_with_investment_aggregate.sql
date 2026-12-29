-- Replaces the investor and transaction tables with the investment aggregate: an investment holds its
-- investor's details and initial amount, and its movements record money added or withdrawn later.
--
-- Nothing is deleted. The old tables are kept, unchanged, as legacy_investor and
-- legacy_investment_transaction, and V3 copies their investors and transactions into the new tables.

ALTER TABLE investment_transaction RENAME TO legacy_investment_transaction;
ALTER TABLE investor RENAME TO legacy_investor;

CREATE TABLE investment (
    id              UUID                     PRIMARY KEY,
    identity_number VARCHAR(40)              NOT NULL,
    investor_name   VARCHAR(120)             NOT NULL,
    email           VARCHAR(160),
    phone_number    VARCHAR(16),
    phone_type      VARCHAR(10)              CHECK (phone_type IN ('MOBILE', 'LANDLINE', 'OTHER')),
    currency        VARCHAR(3)               NOT NULL,
    initial_amount  NUMERIC(19, 2)           NOT NULL CHECK (initial_amount > 0),
    opened_on       DATE                     NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    version         BIGINT                   NOT NULL,
    CHECK ((phone_number IS NULL) = (phone_type IS NULL))
);

CREATE INDEX idx_investment_identity_number ON investment (identity_number);

CREATE TABLE investment_movement (
    id            UUID                     PRIMARY KEY,
    investment_id UUID                     NOT NULL REFERENCES investment (id),
    type          VARCHAR(20)              NOT NULL CHECK (type IN ('TOP_UP', 'WITHDRAWAL')),
    amount        NUMERIC(19, 2)           NOT NULL CHECK (amount > 0),
    currency      VARCHAR(3)               NOT NULL,
    movement_date DATE                     NOT NULL,
    note          VARCHAR(500),
    recorded_at   TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_investment_movement_investment ON investment_movement (investment_id, movement_date);
