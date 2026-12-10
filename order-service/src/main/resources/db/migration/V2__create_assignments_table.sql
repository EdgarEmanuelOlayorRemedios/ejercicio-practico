CREATE TABLE assignments
(
    id          UUID PRIMARY KEY,

    order_id    UUID        NOT NULL,
    driver_id   UUID        NOT NULL,

    assigned_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT fk_assignments_order
        FOREIGN KEY (order_id) REFERENCES orders (id),

    CONSTRAINT uk_assignments_order_id
        UNIQUE (order_id)
);

CREATE INDEX idx_assignments_driver_id
    ON assignments (driver_id);
