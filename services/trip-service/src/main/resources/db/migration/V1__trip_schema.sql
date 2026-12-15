CREATE TABLE operators (               -- nha xe (tenant)
    id      BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name    VARCHAR(255) NOT NULL,
    hotline VARCHAR(20)
);

CREATE TABLE stops (                   -- ben xe / diem don tra
    id       BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name     VARCHAR(255) NOT NULL,
    province VARCHAR(100) NOT NULL,
    address  VARCHAR(500),
    lat      DOUBLE NOT NULL,
    lng      DOUBLE NOT NULL,
    INDEX idx_stops_province (province)
);

CREATE TABLE routes (                  -- tuyen = day diem dung co thu tu
    id           BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    operator_id  BIGINT NOT NULL,
    code         VARCHAR(50) NOT NULL,
    name         VARCHAR(255) NOT NULL,
    price_per_km DECIMAL(10,2) NOT NULL,
    UNIQUE (operator_id, code),
    FOREIGN KEY (operator_id) REFERENCES operators(id)
);

CREATE TABLE route_stops (
    route_id           BIGINT NOT NULL,
    stop_order         INT    NOT NULL,   -- 0..n-1. Chang k = tu stop_order k toi k+1
    stop_id            BIGINT NOT NULL,
    minutes_from_start INT    NOT NULL,
    km_from_start      DOUBLE NOT NULL,
    PRIMARY KEY (route_id, stop_order),
    FOREIGN KEY (route_id) REFERENCES routes(id) ON DELETE CASCADE,
    FOREIGN KEY (stop_id) REFERENCES stops(id)
);

CREATE TABLE buses (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    operator_id BIGINT NOT NULL,
    plate       VARCHAR(20) NOT NULL UNIQUE,
    type        VARCHAR(30) NOT NULL,     -- SLEEPER_34, LIMOUSINE_22, SEAT_29
    seat_count  INT NOT NULL CHECK (seat_count BETWEEN 1 AND 60),
    FOREIGN KEY (operator_id) REFERENCES operators(id)
);

CREATE TABLE schedules (               -- lich co dinh: tuyen X chay luc HH:mm moi ngay
    id             BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    route_id       BIGINT NOT NULL,
    bus_id         BIGINT NOT NULL,
    departure_time TIME   NOT NULL,
    active         BOOLEAN NOT NULL DEFAULT TRUE,
    FOREIGN KEY (route_id) REFERENCES routes(id),
    FOREIGN KEY (bus_id) REFERENCES buses(id)
);

CREATE TABLE trips (                   -- chuyen cu the (sinh tu schedule)
    id             BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    route_id       BIGINT NOT NULL,
    bus_id         BIGINT NOT NULL,
    operator_id    BIGINT NOT NULL,
    schedule_id    BIGINT,
    departure_time DATETIME(6) NOT NULL,   -- UTC
    seat_count     INT NOT NULL,
    stop_count     INT NOT NULL,
    status         VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',  -- SCHEDULED, RUNNING, COMPLETED, CANCELLED
    UNIQUE (schedule_id, departure_time),                      -- chay job sinh chuyen nhieu lan van an toan
    INDEX idx_trips_route_departure (route_id, departure_time),
    FOREIGN KEY (route_id) REFERENCES routes(id),
    FOREIGN KEY (bus_id) REFERENCES buses(id),
    FOREIGN KEY (operator_id) REFERENCES operators(id),
    FOREIGN KEY (schedule_id) REFERENCES schedules(id)
);
