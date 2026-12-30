CREATE TABLE bizora_security_role (
    id UUID PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    version BIGINT NOT NULL
);

CREATE TABLE bizora_security_role_permission (
    role_id UUID NOT NULL REFERENCES bizora_security_role(id),
    permission VARCHAR(50) NOT NULL,
    PRIMARY KEY (role_id, permission)
);

CREATE TABLE bizora_security_user (
    id UUID PRIMARY KEY,
    user_name VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE', 'LOCKED', 'DISABLED')),
    failed_logins INTEGER NOT NULL,
    logged_in BOOLEAN NOT NULL,
    last_login_at TIMESTAMP WITH TIME ZONE,
    last_logout_at TIMESTAMP WITH TIME ZONE,
    version BIGINT NOT NULL
);

CREATE TABLE bizora_security_user_role (
    user_id UUID NOT NULL REFERENCES bizora_security_user(id),
    role_id UUID NOT NULL REFERENCES bizora_security_role(id),
    PRIMARY KEY (user_id, role_id)
);

-- The built-in role. Its permissions come from the code.
INSERT INTO bizora_security_role (id, name, version)
VALUES ('00000000-0000-0000-0000-000000000001', 'ADMIN', 0);
