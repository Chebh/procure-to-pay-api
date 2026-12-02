CREATE TABLE app_users (
    id UUID PRIMARY KEY,
    username VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN (
        'REQUESTER', 'APPROVER', 'MANAGER', 'BUYER', 'FINANCE', 'ADMIN', 'AUDITOR'
    )),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE TABLE app_settings (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    bootstrap_completed BOOLEAN NOT NULL DEFAULT FALSE
);
INSERT INTO app_settings (id, bootstrap_completed) VALUES (1, FALSE);
