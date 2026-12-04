CREATE TABLE login_history (
    id           BIGSERIAL PRIMARY KEY,
    user_id      UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    logged_in_at TIMESTAMPTZ  NOT NULL,
    ip_address   VARCHAR(45),
    user_agent   VARCHAR(255)
);

CREATE INDEX idx_login_history_user_time ON login_history (user_id, logged_in_at DESC);
