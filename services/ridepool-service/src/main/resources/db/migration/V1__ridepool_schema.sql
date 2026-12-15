CREATE TABLE pool_vehicles (
    id       VARCHAR(20) NOT NULL PRIMARY KEY,  -- bien so
    capacity INT NOT NULL,
    lat      DOUBLE NOT NULL,                   -- vi tri cho (cap nhat tu tracking trong thuc te)
    lng      DOUBLE NOT NULL,
    active   BOOLEAN NOT NULL DEFAULT TRUE
);

-- MySQL khong co SEQUENCE: thuat toan can biet id lo trinh truoc khi luu -> cap id tu bang dem
-- bang UPDATE ... LAST_INSERT_ID(v + 1) (nguyen tu, khong trung giua nhieu instance).
CREATE TABLE pool_trip_seq (v BIGINT NOT NULL);
INSERT INTO pool_trip_seq (v) VALUES (0);

-- Khoa "chi 1 instance chay ghep xe moi luc": SELECT ... FOR UPDATE SKIP LOCKED, tu nha khi commit.
CREATE TABLE job_locks (name VARCHAR(50) NOT NULL PRIMARY KEY);
INSERT INTO job_locks (name) VALUES ('ridepool-matcher');

CREATE TABLE pool_trips (
    id            BIGINT NOT NULL PRIMARY KEY,   -- cap tu pool_trip_seq
    vehicle_id    VARCHAR(20) NOT NULL,
    capacity      INT NOT NULL,
    origin_lat    DOUBLE NOT NULL,
    origin_lng    DOUBLE NOT NULL,
    depart_at     DATETIME(6) NOT NULL,
    status        VARCHAR(20) NOT NULL,          -- PLANNED (con nhan khach), DEPARTED, COMPLETED, CANCELLED
    stops_json    TEXT NOT NULL,                 -- [{requestId,type,lat,lng}] theo thu tu
    total_km      DOUBLE NOT NULL DEFAULT 0,
    total_minutes DOUBLE NOT NULL DEFAULT 0,
    version       BIGINT NOT NULL DEFAULT 0,     -- optimistic lock: 2 ben cung sua 1 lo trinh -> 1 ben that bai
    created_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_pool_trips_status (status, depart_at),
    FOREIGN KEY (vehicle_id) REFERENCES pool_vehicles(id)
);

CREATE TABLE ride_requests (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    pickup_lat      DOUBLE NOT NULL,
    pickup_lng      DOUBLE NOT NULL,
    dropoff_lat     DOUBLE NOT NULL,
    dropoff_lng     DOUBLE NOT NULL,
    earliest_pickup DATETIME(6) NOT NULL,
    latest_pickup   DATETIME(6) NOT NULL,
    passengers      INT NOT NULL CHECK (passengers BETWEEN 1 AND 3),
    status          VARCHAR(20) NOT NULL,     -- OPEN, MATCHED, EXPIRED, CANCELLED
    pool_trip_id    BIGINT,
    pickup_eta      DATETIME(6),
    distance_km     DOUBLE NOT NULL,
    fare            DECIMAL(12,0) NOT NULL,
    platform_fee    DECIMAL(12,0) NOT NULL,
    created_at      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version         BIGINT NOT NULL DEFAULT 0,
    INDEX idx_ride_requests_status (status, latest_pickup),
    INDEX idx_ride_requests_user (user_id, created_at DESC),
    FOREIGN KEY (pool_trip_id) REFERENCES pool_trips(id)
);
