CREATE TABLE bizora_product_management_lock (id INTEGER PRIMARY KEY);
INSERT INTO bizora_product_management_lock (id) VALUES (1);

CREATE TABLE bizora_product_unit (
    id UUID PRIMARY KEY, name VARCHAR(120) NOT NULL, note VARCHAR(500),
    type VARCHAR(50) NOT NULL, version BIGINT NOT NULL DEFAULT 0
);
CREATE TABLE bizora_product_unit_factor (
    unit_id UUID NOT NULL REFERENCES bizora_product_unit(id),
    target_id UUID NOT NULL REFERENCES bizora_product_unit(id),
    factor NUMERIC(38,12) NOT NULL CHECK (factor > 0),
    PRIMARY KEY (unit_id, target_id), CHECK (unit_id <> target_id)
);
CREATE TABLE bizora_product_category (
    id UUID PRIMARY KEY, name VARCHAR(120) NOT NULL, note VARCHAR(500),
    parent_id UUID REFERENCES bizora_product_category(id),
    version BIGINT NOT NULL DEFAULT 0, CHECK (id <> parent_id)
);
CREATE INDEX ix_product_category_parent ON bizora_product_category(parent_id);
CREATE TABLE bizora_product_feature (
    id UUID PRIMARY KEY, feature_value VARCHAR(120) NOT NULL, note VARCHAR(500),
    type VARCHAR(50) NOT NULL, version BIGINT NOT NULL DEFAULT 0
);
CREATE TABLE bizora_product (
    id UUID PRIMARY KEY, name VARCHAR(120) NOT NULL, type VARCHAR(50) NOT NULL,
    unit_id UUID NOT NULL REFERENCES bizora_product_unit(id),
    introduction_date DATE, discontinuation_date DATE, support_discontinuation_date DATE,
    comment VARCHAR(500), version BIGINT NOT NULL DEFAULT 0,
    CHECK (introduction_date <= discontinuation_date),
    CHECK (introduction_date <= support_discontinuation_date),
    CHECK (discontinuation_date <= support_discontinuation_date)
);
CREATE INDEX ix_product_unit ON bizora_product(unit_id);
CREATE TABLE bizora_product_identification (
    product_id UUID NOT NULL REFERENCES bizora_product(id),
    id UUID NOT NULL, code VARCHAR(50) NOT NULL, type VARCHAR(50) NOT NULL, note VARCHAR(500),
    PRIMARY KEY (product_id, id), UNIQUE (product_id, type, code)
);
CREATE TABLE bizora_product_component (
    product_id UUID NOT NULL REFERENCES bizora_product(id),
    id UUID NOT NULL, component_id UUID NOT NULL REFERENCES bizora_product(id),
    quantity NUMERIC(38,12) NOT NULL CHECK (quantity > 0), type VARCHAR(50) NOT NULL,
    starts_on DATE, ends_on DATE, note VARCHAR(500), PRIMARY KEY (product_id, id),
    CHECK (product_id <> component_id), CHECK (starts_on <= ends_on)
);
CREATE INDEX ix_product_component_target ON bizora_product_component(component_id);
CREATE TABLE bizora_product_classification (
    product_id UUID NOT NULL REFERENCES bizora_product(id),
    id UUID NOT NULL, category_id UUID NOT NULL REFERENCES bizora_product_category(id),
    starts_on DATE, ends_on DATE, is_primary BOOLEAN NOT NULL, comment VARCHAR(500),
    PRIMARY KEY (product_id, id), CHECK (starts_on <= ends_on)
);
CREATE INDEX ix_product_classification_category ON bizora_product_classification(category_id);
CREATE TABLE bizora_product_feature_applicability (
    product_id UUID NOT NULL REFERENCES bizora_product(id),
    id UUID NOT NULL, feature_id UUID NOT NULL REFERENCES bizora_product_feature(id),
    starts_on DATE, ends_on DATE, category VARCHAR(50) NOT NULL,
    PRIMARY KEY (product_id, id), CHECK (starts_on <= ends_on)
);
CREATE INDEX ix_product_applicability_feature ON bizora_product_feature_applicability(feature_id);
CREATE TABLE bizora_product_price (
    product_id UUID NOT NULL REFERENCES bizora_product(id),
    id UUID NOT NULL, amount NUMERIC(38,12) NOT NULL CHECK (amount >= 0),
    currency VARCHAR(3) NOT NULL, type VARCHAR(50) NOT NULL, starts_on DATE, ends_on DATE,
    area_id VARCHAR(120), category_id UUID REFERENCES bizora_product_category(id),
    organization_id VARCHAR(120), customer_id VARCHAR(120), feature_id UUID REFERENCES bizora_product_feature(id),
    quantity_min NUMERIC(38,12), quantity_max NUMERIC(38,12),
    order_min NUMERIC(38,12), order_max NUMERIC(38,12), sale_type VARCHAR(50) NOT NULL,
    PRIMARY KEY (product_id, id), CHECK (starts_on <= ends_on),
    CHECK ((quantity_min IS NULL AND quantity_max IS NULL)
        OR (quantity_min IS NOT NULL AND quantity_max IS NOT NULL AND quantity_min >= 0 AND quantity_min <= quantity_max)),
    CHECK ((order_min IS NULL AND order_max IS NULL)
        OR (order_min IS NOT NULL AND order_max IS NOT NULL AND order_min >= 0 AND order_min <= order_max))
);
CREATE INDEX ix_product_price_category ON bizora_product_price(category_id);
CREATE INDEX ix_product_price_feature ON bizora_product_price(feature_id);
CREATE TABLE bizora_product_cost (
    product_id UUID NOT NULL REFERENCES bizora_product(id),
    id UUID NOT NULL, amount NUMERIC(38,12) NOT NULL CHECK (amount >= 0),
    currency VARCHAR(3) NOT NULL, type VARCHAR(50) NOT NULL, starts_on DATE, ends_on DATE,
    area_id VARCHAR(120), feature_id UUID REFERENCES bizora_product_feature(id), party_id VARCHAR(120),
    PRIMARY KEY (product_id, id), CHECK (starts_on <= ends_on)
);
CREATE INDEX ix_product_cost_feature ON bizora_product_cost(feature_id);
CREATE TABLE bizora_product_supplier (
    product_id UUID NOT NULL REFERENCES bizora_product(id),
    id UUID NOT NULL, supplier_id VARCHAR(120) NOT NULL,
    starts_on DATE, ends_on DATE, note VARCHAR(500),
    PRIMARY KEY (product_id, id), CHECK (starts_on <= ends_on)
);
