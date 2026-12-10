CREATE EXTENSION IF NOT EXISTS "pgcrypto";

--- Users
CREATE TYPE user_status AS ENUM (
    'ACTIVE',
    'INACTIVE',
    'PENDING_VERIFICATION'
);

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cpf VARCHAR(11) UNIQUE NOT NULL,
    name VARCHAR(150) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(100) NOT NULL,
    status user_status NOT NULL DEFAULT 'PENDING_VERIFICATION',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    token_version INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE user_security_state (
    user_id UUID PRIMARY KEY,

    failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    locked_until TIMESTAMPTZ,

    updated_at TIMESTAMPTZ,

    -- User register
    verification_code_hash VARCHAR(100),
    verification_code_expires_at TIMESTAMPTZ,
    verification_resend_available_at TIMESTAMPTZ,

    -- Activation account
    failed_activation_account_attempts INTEGER NOT NULL DEFAULT 0,
    activation_account_blocked_until TIMESTAMPTZ,

    -- User change email
    change_email_verification_code_hash VARCHAR(100),
    pending_email_change VARCHAR(100),
    change_email_verification_code_expires_at TIMESTAMPTZ,

    change_email_request_attempts INTEGER NOT NULL DEFAULT 0,
    change_email_blocked_until TIMESTAMPTZ,

    change_email_confirm_attempts INTEGER NOT NULL DEFAULT 0,
    change_email_confirm_blocked_until TIMESTAMPTZ,

    CONSTRAINT fk_user_security_state_user
        FOREIGN KEY (user_id)
        REFERENCES users (id)
        ON DELETE CASCADE
);

--- Accounts
CREATE TYPE account_status AS ENUM (
    'ACTIVE',
    'BLOCKED',
    'CLOSED'
);

CREATE TYPE account_type AS ENUM (
    'CHECKING',
    'SAVING'
);

CREATE TABLE account (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    account_number VARCHAR(9) NOT NULL UNIQUE,
    account_type account_type NOT NULL,
    balance NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    status account_status NOT NULL DEFAULT 'ACTIVE',
    version BIGINT NOT NULL DEFAULT 0,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ,

    CONSTRAINT fk_account_user
        FOREIGN KEY (user_id)
        REFERENCES users (id),

    -- Opcional: garante saldo não negativo no banco
    CONSTRAINT chk_account_balance
        CHECK (balance >= 0)
);

CREATE INDEX idx_account_user_id ON account (user_id);

CREATE TABLE account_security_state (
    account_id UUID PRIMARY KEY,

    code_hash_closure_request VARCHAR(100),
    code_closure_request_expires_at TIMESTAMPTZ,

    closure_confirm_attempts INTEGER NOT NULL DEFAULT 0,
    closure_request_blocked_until TIMESTAMPTZ,
    closure_confirm_blocked_until TIMESTAMPTZ,
    created_at TIMESTAMPTZ,

    CONSTRAINT fk_account_security_state_account
        FOREIGN KEY (account_id)
        REFERENCES account (id)
        ON DELETE CASCADE
);

--- Transactions
CREATE TYPE transaction_type AS ENUM (
    'TRANSFER', 'DEPOSIT', 'WITHDRAWAL'
);

CREATE TYPE transaction_status AS ENUM (
    'PENDING', 'COMPLETED', 'FAILED'
);

CREATE TABLE transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    from_account_id UUID,
    to_account_id UUID,

    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(5) NOT NULL DEFAULT 'BRL',

    transaction_type transaction_type NOT NULL,
    transaction_status transaction_status NOT NULL,

    description VARCHAR(255),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_transaction_from_account
        FOREIGN KEY (from_account_id)
        REFERENCES account (id),

    CONSTRAINT fk_transaction_to_account
        FOREIGN KEY (to_account_id)
        REFERENCES account (id),

    CONSTRAINT chk_transaction_amount
        CHECK (amount > 0)
);

CREATE UNIQUE INDEX uq_account_user_type_active
ON account (user_id, account_type)
WHERE status <> 'CLOSED';
