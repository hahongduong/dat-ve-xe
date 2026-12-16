-- Chuyen sang mo hinh XE GHEP (tai xe tu chay, khong con nha xe / xe khach nhieu diem dung).
-- Du lieu dat ve xe khach demo cu khong con chuyen tuong ung -> xoa.
DELETE FROM booking_seats;
DELETE FROM bookings;
DELETE FROM trip_seats;
DELETE FROM trip_inventory;

-- operator_id tu nay = id ho so tai xe (trip-service drivers.id)
ALTER TABLE bookings
    ADD COLUMN route_name        VARCHAR(150),
    ADD COLUMN departure_time    DATETIME(6),
    ADD COLUMN passengers        INT NOT NULL DEFAULT 1,
    ADD COLUMN whole_car         BOOLEAN NOT NULL DEFAULT FALSE,           -- bao ca xe
    ADD COLUMN payment_method    VARCHAR(10) NOT NULL DEFAULT 'ONLINE',    -- CASH (tra tai xe) | ONLINE
    ADD COLUMN cash_collected    BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN surcharge         DECIMAL(12,0) NOT NULL DEFAULT 0,         -- phu thu don / tra xa
    ADD COLUMN pickup_area_id    BIGINT,
    ADD COLUMN pickup_area_name  VARCHAR(150),
    ADD COLUMN pickup_address    VARCHAR(300),
    ADD COLUMN dropoff_area_id   BIGINT,
    ADD COLUMN dropoff_area_name VARCHAR(150),
    ADD COLUMN dropoff_address   VARCHAR(300),
    ADD COLUMN contact_name      VARCHAR(100),
    ADD COLUMN contact_phone     VARCHAR(20),
    ADD COLUMN note              VARCHAR(300),
    ADD COLUMN ride_status       VARCHAR(15) NOT NULL DEFAULT 'WAITING',   -- WAITING, PICKED_UP, DROPPED_OFF, NO_SHOW
    ADD COLUMN client_ip         VARCHAR(64),
    ADD INDEX idx_bookings_trip_status (trip_id, status),
    ADD INDEX idx_bookings_ip (client_ip, created_at),
    ADD INDEX idx_bookings_driver_dep (operator_id, departure_time);
