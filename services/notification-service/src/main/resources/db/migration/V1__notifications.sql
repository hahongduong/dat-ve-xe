CREATE TABLE notifications (
    id         BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT NOT NULL,
    channel    VARCHAR(20) NOT NULL,     -- EMAIL, IN_APP
    type       VARCHAR(40) NOT NULL,     -- TICKET_ISSUED, BOOKING_CANCELLED, REFUNDED, RIDE_MATCHED
    recipient  VARCHAR(255),
    title      VARCHAR(255) NOT NULL,
    body       TEXT NOT NULL,
    status     VARCHAR(20) NOT NULL,     -- SENT, FAILED
    error      VARCHAR(500),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_notifications_user (user_id, created_at DESC)
);
