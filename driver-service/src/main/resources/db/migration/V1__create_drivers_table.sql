CREATE TABLE drivers
(
    id             UUID PRIMARY KEY,
    name           VARCHAR(150) NOT NULL,
    license_number VARCHAR(50)  NOT NULL,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,

    CONSTRAINT uk_drivers_license_number
        UNIQUE (license_number)
);
