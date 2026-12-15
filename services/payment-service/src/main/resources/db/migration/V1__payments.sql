CREATE TABLE payments (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    booking_id      BIGINT NOT NULL UNIQUE,     -- 1 don = 1 giao dich -> nhan BookingCreated 2 lan cung khong tao 2 payment
    user_id         BIGINT NOT NULL,
    amount          DECIMAL(12,0) NOT NULL,
    status          VARCHAR(20) NOT NULL,       -- PENDING, SUCCEEDED, FAILED, REFUNDED, CANCELLED
    provider_txn_id VARCHAR(64),
    failure_reason  VARCHAR(100),
    created_at      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version         BIGINT NOT NULL DEFAULT 0
);
