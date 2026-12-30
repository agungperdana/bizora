-- Fails if two investments already share an email address; correct those rows first.
UPDATE bizora_investment SET email = LOWER(TRIM(email));

ALTER TABLE bizora_investment ADD CONSTRAINT uq_bizora_investment_email UNIQUE (email);
