CREATE TABLE users
(
    id            UUID PRIMARY KEY,

    username      VARCHAR(100) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    active        BOOLEAN      NOT NULL,

    CONSTRAINT uk_users_username
        UNIQUE (username),

    CONSTRAINT chk_users_role
        CHECK (role IN ('USER'))
);
