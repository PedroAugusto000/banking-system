CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- =========================
-- Users
-- =========================
CREATE TYPE user_status AS ENUM (
    'ACTIVE',
    'INACTIVE',
    'PENDING_VERIFICATION'
);

CREATE TABLE users (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cpf           VARCHAR(11)  UNIQUE NOT NULL,
    name          VARCHAR(150) NOT NULL,
    email         VARCHAR(100) UNIQUE NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    status        user_status  NOT NULL DEFAULT 'PENDING_VERIFICATION',
    token_version INTEGER      NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE user_security_states (
    user_id UUID PRIMARY KEY,

    -- Login
    login_failed_attempts INTEGER NOT NULL DEFAULT 0,
    login_blocked_until   TIMESTAMPTZ,

    -- Account activation
    activation_code_hash           VARCHAR(100),
    activation_code_expires_at     TIMESTAMPTZ,
    activation_resend_available_at TIMESTAMPTZ,
    activation_failed_attempts     INTEGER NOT NULL DEFAULT 0,
    activation_blocked_until       TIMESTAMPTZ,

    -- Email change
    email_change_pending_email            VARCHAR(100),
    email_change_code_hash                VARCHAR(100),
    email_change_code_expires_at          TIMESTAMPTZ,
    email_change_request_failed_attempts  INTEGER NOT NULL DEFAULT 0,
    email_change_request_blocked_until    TIMESTAMPTZ,
    email_change_confirm_failed_attempts  INTEGER NOT NULL DEFAULT 0,
    email_change_confirm_blocked_until    TIMESTAMPTZ,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_user_security_states_user
        FOREIGN KEY (user_id)
        REFERENCES users (id)
        ON DELETE CASCADE
);

-- =========================
-- Accounts
-- =========================
CREATE TYPE account_status AS ENUM (
    'ACTIVE',
    'BLOCKED',
    'CLOSED'
);

CREATE TYPE account_type AS ENUM (
    'CHECKING',
    'SAVINGS'
);

CREATE TABLE accounts (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id        UUID           NOT NULL,
    account_number VARCHAR(9)     NOT NULL UNIQUE,
    type           account_type   NOT NULL,
    status         account_status NOT NULL DEFAULT 'ACTIVE',
    balance        NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    version        BIGINT         NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMPTZ    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_accounts_user
        FOREIGN KEY (user_id)
        REFERENCES users (id),

    -- Guarantees non-negative balance at database level
    CONSTRAINT chk_accounts_balance
        CHECK (balance >= 0)
);

CREATE INDEX idx_accounts_user_id ON accounts (user_id);

-- One non-closed account per type for each user
CREATE UNIQUE INDEX uq_accounts_user_type_active
    ON accounts (user_id, type)
    WHERE status <> 'CLOSED';

CREATE TABLE account_security_states (
    account_id UUID PRIMARY KEY,

    -- Account closure
    closure_code_hash                VARCHAR(100),
    closure_code_expires_at          TIMESTAMPTZ,

    closure_confirm_failed_attempts  INTEGER NOT NULL DEFAULT 0,
    closure_request_failed_attempts  INTEGER NOT NULL DEFAULT 0,
    closure_request_blocked_until    TIMESTAMPTZ,
    closure_confirm_blocked_until    TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_account_security_states_account
        FOREIGN KEY (account_id)
        REFERENCES accounts (id)
        ON DELETE CASCADE
);

-- =========================
-- Transactions
-- =========================
CREATE TYPE transaction_type AS ENUM (
    'TRANSFER',
    'DEPOSIT',
    'WITHDRAWAL'
);

CREATE TYPE transaction_status AS ENUM (
    'PENDING',
    'COMPLETED',
    'FAILED'
);

CREATE TABLE transactions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    from_account_id UUID,
    to_account_id   UUID,
    amount          NUMERIC(19, 2)     NOT NULL,
    currency        VARCHAR(5)         NOT NULL DEFAULT 'BRL',
    type            transaction_type   NOT NULL,
    status          transaction_status NOT NULL,
    description     VARCHAR(255),
    created_at      TIMESTAMPTZ        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_transactions_from_account
        FOREIGN KEY (from_account_id)
        REFERENCES accounts (id),

    CONSTRAINT fk_transactions_to_account
        FOREIGN KEY (to_account_id)
        REFERENCES accounts (id),

    CONSTRAINT chk_transactions_amount
        CHECK (amount > 0)
);

CREATE UNIQUE INDEX uk_account_user_type_active
ON accounts (user_id, account_type)
WHERE status <> 'CLOSED';

CREATE INDEX idx_transactions_from_account_id ON transactions (from_account_id);

CREATE INDEX idx_transactions_to_account_id   ON transactions (to_account_id);