-- Tu dong co trong moi service dung common-outbox (Flyway quet ca classpath trong jar).
-- Outbox: ghi su kien CUNG transaction voi du lieu nghiep vu -> khong bao gio "luu DB xong ma mat su kien".
-- Thoi gian luu theo UTC (ket noi JDBC dat connectionTimeZone=UTC).
CREATE TABLE outbox_events (
    id           CHAR(36)     NOT NULL PRIMARY KEY,   -- eventId (UUID)
    topic        VARCHAR(100) NOT NULL,
    msg_key      VARCHAR(100) NOT NULL,
    payload      TEXT         NOT NULL,
    created_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    published_at DATETIME(6),
    attempts     INT          NOT NULL DEFAULT 0,
    INDEX idx_outbox_unpublished (published_at, created_at)
);

-- Idempotent consumer: Kafka giao "it nhat 1 lan" -> nho eventId da xu ly de bo qua ban trung.
CREATE TABLE processed_events (
    event_id     VARCHAR(64)  NOT NULL,
    consumer     VARCHAR(100) NOT NULL,
    processed_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (event_id, consumer)
);
