-- V4: Enterprise authentication features
-- Password reset tokens table

CREATE TABLE password_reset_tokens (
    id BIGSERIAL PRIMARY KEY,
    token VARCHAR(100) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    expiry_date TIMESTAMP NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_prt_token ON password_reset_tokens (token);
CREATE INDEX idx_prt_user_id ON password_reset_tokens (user_id);

-- Add foreign key to users table
ALTER TABLE password_reset_tokens
    ADD CONSTRAINT fk_prt_user
    FOREIGN KEY (user_id) REFERENCES users (id)
    ON DELETE CASCADE;
