CREATE TABLE attachments
(
    id            UUID PRIMARY KEY,

    assignment_id UUID         NOT NULL,
    type          VARCHAR(20)  NOT NULL,

    original_name VARCHAR(255) NOT NULL,
    storage_key   VARCHAR(100) NOT NULL,
    content_type  VARCHAR(100) NOT NULL,
    size          BIGINT       NOT NULL,

    created_at    TIMESTAMPTZ  NOT NULL,

    CONSTRAINT fk_attachments_assignment
        FOREIGN KEY (assignment_id) REFERENCES assignments (id),

    CONSTRAINT uk_attachments_storage_key
        UNIQUE (storage_key),

    CONSTRAINT chk_attachments_type
        CHECK (type IN ('DOCUMENT', 'IMAGE')),

    CONSTRAINT chk_attachments_size
        CHECK (size > 0)
);

CREATE INDEX idx_attachments_assignment_id
    ON attachments (assignment_id);
