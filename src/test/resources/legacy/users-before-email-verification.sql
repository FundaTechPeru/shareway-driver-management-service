-- The users table as it existed before email verification (no email_verified column), with one account.
-- The password hash is BCrypt for "Secret123".
CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    role VARCHAR(20) NOT NULL,
    license_number VARCHAR(12) UNIQUE,
    driver_status VARCHAR(30),
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

INSERT INTO users (id, email, password_hash, full_name, phone, role, created_at)
VALUES ('6f1c2a4e-1f0b-4c55-9d1e-2b9a3c7d8e01', 'old.user@upc.edu.pe',
        '$2a$10$MNPIpWsFBxPHP5URBjiUi.OW8dv.Dxf4LNpJ46T3C5smTbmPfkQ5K', 'Legacy User', '+51987654321', 'PASSENGER', CURRENT_TIMESTAMP);
