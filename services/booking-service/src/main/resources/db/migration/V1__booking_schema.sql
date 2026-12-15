-- Ban sao toi thieu cua chuyen (nhan tu su kien TripCreated) -> booking khong can goi trip-service de biet so ghe.
CREATE TABLE trip_inventory (
    trip_id        BIGINT NOT NULL PRIMARY KEY,
    operator_id    BIGINT NOT NULL,
    seat_count     INT NOT NULL,
    stop_count     INT NOT NULL CHECK (stop_count BETWEEN 2 AND 32),
    departure_time DATETIME(6) NOT NULL    -- UTC
);

-- NGUON SU THAT ve ghe da ban. sold_mask: bit k = 1 neu chang k (diem k -> k+1) da ban.
-- Chong ban trung: UPDATE ... WHERE (sold_mask & :mask) = 0  -> chi 1 giao dich thang (InnoDB khoa dong).
CREATE TABLE trip_seats (
    trip_id   BIGINT NOT NULL,
    seat_no   INT    NOT NULL,
    sold_mask BIGINT NOT NULL DEFAULT 0,
    version   BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (trip_id, seat_no),
    FOREIGN KEY (trip_id) REFERENCES trip_inventory(trip_id)
);

-- Cac khoan tien cua moi don (doi soat voi nha xe):
--   amount            = ticket_amount + service_fee  (khach tra)
--   commission_amount = ticket_amount * ty le hoa hong cua nha xe
--   operator_payout   = ticket_amount - commission_amount  (nen tang tra cho nha xe)
--   doanh thu nen tang = service_fee + commission_amount
CREATE TABLE bookings (
    id                BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT NOT NULL,
    user_email        VARCHAR(255),
    trip_id           BIGINT NOT NULL,
    operator_id       BIGINT,
    from_stop         INT NOT NULL,
    to_stop           INT NOT NULL,
    segment_mask      BIGINT NOT NULL,
    ticket_amount     DECIMAL(12,0) NOT NULL DEFAULT 0,
    service_fee       DECIMAL(12,0) NOT NULL DEFAULT 0,
    amount            DECIMAL(12,0) NOT NULL,
    commission_rate   DECIMAL(5,4)  NOT NULL DEFAULT 0,
    commission_amount DECIMAL(12,0) NOT NULL DEFAULT 0,
    operator_payout   DECIMAL(12,0) NOT NULL DEFAULT 0,
    refund_amount     DECIMAL(12,0),
    status            VARCHAR(20) NOT NULL,      -- PENDING_PAYMENT, CONFIRMED, CANCELLED
    hold_id           VARCHAR(40) NOT NULL,
    hold_expires_at   DATETIME(6) NOT NULL,
    ticket_code       VARCHAR(20) UNIQUE,
    cancel_reason     VARCHAR(50),
    idempotency_key   VARCHAR(100),
    created_at        DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at        DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version           BIGINT NOT NULL DEFAULT 0,
    CHECK (from_stop < to_stop),
    UNIQUE (user_id, idempotency_key),           -- bam "Dat ve" 2 lan khong tao 2 don
    INDEX idx_bookings_status_expiry (status, hold_expires_at),       -- job huy don qua han giu ghe
    INDEX idx_bookings_user (user_id, created_at DESC),
    INDEX idx_bookings_revenue (created_at, operator_id, status),      -- bao cao doi soat
    FOREIGN KEY (trip_id) REFERENCES trip_inventory(trip_id)
);

CREATE TABLE booking_seats (
    booking_id BIGINT NOT NULL,
    seat_no    INT NOT NULL,
    PRIMARY KEY (booking_id, seat_no),
    FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE
);
