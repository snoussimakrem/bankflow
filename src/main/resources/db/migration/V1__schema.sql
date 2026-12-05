CREATE TABLE app_users (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL
);

CREATE TABLE accounts (
    id BIGSERIAL PRIMARY KEY,
    account_number VARCHAR(255) NOT NULL UNIQUE,
    owner_id BIGINT NOT NULL REFERENCES app_users(id),
    balance NUMERIC(19,2) NOT NULL DEFAULT 0,
    currency VARCHAR(255) NOT NULL,
    status VARCHAR(30) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT positive_balance CHECK (balance >= 0)
);

CREATE TABLE bank_operations (
    id BIGSERIAL PRIMARY KEY,
    reference VARCHAR(255) NOT NULL UNIQUE,
    type VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    amount NUMERIC(19,2) NOT NULL CHECK (amount > 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    source_id BIGINT REFERENCES accounts(id),
    destination_id BIGINT REFERENCES accounts(id)
);

CREATE INDEX idx_operations_source ON bank_operations(source_id, created_at DESC);
CREATE INDEX idx_operations_destination ON bank_operations(destination_id, created_at DESC);
