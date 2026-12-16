-- =====================================================================
-- CHUYEN SANG MO HINH XE GHEP: KHONG CON NHA XE, CHI CO TAI XE.
-- Tai xe tu dang ky (GPLX + xe cua minh), tu lap ke hoach chay. Chuyen chi hien cho khach tim
-- khi tai xe vao app XAC NHAN CHAY (trang thai OPEN).
-- Bo toan bo mo hinh xe khach cu (nha xe, ben xe, tuyen nhieu diem dung, xe giuong nam).
-- =====================================================================
DROP TABLE trips;
DROP TABLE schedules;
DROP TABLE buses;
DROP TABLE route_stops;
DROP TABLE routes;
DROP TABLE stops;
DROP TABLE operators;

-- Khu vuc don / tra: xe ghep don tan nha trong khu vuc. Quan tri vien quan ly danh muc nay.
CREATE TABLE areas (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    province    VARCHAR(100) NOT NULL,          -- tinh / thanh (dia gioi sau sap nhap 07/2025)
    name        VARCHAR(255) NOT NULL,          -- ten khu vuc hien cho khach
    description VARCHAR(500),                   -- cac phuong / xa / dia danh trong khu vuc
    lat         DOUBLE NOT NULL,
    lng         DOUBLE NOT NULL,
    active      BOOLEAN NOT NULL DEFAULT TRUE,
    INDEX idx_areas_province (province)
);

-- Ho so tai xe. Tai khoan dang nhap o user-service (user_id); JWT claim operatorId = drivers.id.
CREATE TABLE drivers (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT NOT NULL UNIQUE,
    full_name       VARCHAR(255) NOT NULL,
    phone           VARCHAR(20)  NOT NULL,
    license_class   VARCHAR(20)  NOT NULL,      -- B, D1, D2, D, B2_OLD, D_OLD...
    license_number  VARCHAR(20)  NOT NULL,
    license_expiry  DATE         NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',  -- PENDING (cho duyet GPLX), ACTIVE, LOCKED
    commission_rate DECIMAL(5,4) NOT NULL DEFAULT 0.1000,     -- nen tang thu 10% cuoc
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);
ALTER TABLE drivers AUTO_INCREMENT = 100;

-- Xe cua tai xe. Hang GPLX phai du cho so cho khach.
CREATE TABLE vehicles (
    id                  BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    driver_id           BIGINT NOT NULL,
    plate               VARCHAR(20) NOT NULL UNIQUE,
    type                VARCHAR(20) NOT NULL,          -- SEDAN_4, SUV_7, LIMO_9, LIMO_11, VAN_16
    seat_count          INT NOT NULL,                  -- so cho khach (khong ke tai xe)
    brand_model         VARCHAR(100) NOT NULL,
    color               VARCHAR(30),
    manufacture_year    INT,
    status              VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',  -- ACTIVE, MAINTENANCE, INACTIVE
    registration_expiry DATE,                          -- han dang kiem
    insurance_expiry    DATE,                          -- han bao hiem
    amenities           VARCHAR(300),                  -- csv: wifi,nuoc,sac,cop_rong,thu_cung...
    FOREIGN KEY (driver_id) REFERENCES drivers(id)
);

-- Tuyen quen chay cua tai xe (1 chieu): tinh di -> tinh den, khu vuc don / tra, gia.
CREATE TABLE routes (
    id                   BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    driver_id            BIGINT NOT NULL,
    origin_province      VARCHAR(100) NOT NULL,
    destination_province VARCHAR(100) NOT NULL,
    distance_km          DOUBLE NOT NULL,
    duration_minutes     INT NOT NULL,
    seat_price           DECIMAL(12,0) NOT NULL,
    whole_car_price      DECIMAL(12,0),                 -- gia bao ca xe; null = khong nhan bao xe
    active               BOOLEAN NOT NULL DEFAULT TRUE,
    INDEX idx_routes_od (origin_province, destination_province),
    FOREIGN KEY (driver_id) REFERENCES drivers(id)
);

-- side = PICKUP (don, dau di) / DROPOFF (tra, dau den). Phu thu: vd don san bay.
CREATE TABLE route_areas (
    route_id  BIGINT NOT NULL,
    area_id   BIGINT NOT NULL,
    side      VARCHAR(10) NOT NULL,
    surcharge DECIMAL(12,0) NOT NULL DEFAULT 0,
    PRIMARY KEY (route_id, area_id, side),
    FOREIGN KEY (route_id) REFERENCES routes(id) ON DELETE CASCADE,
    FOREIGN KEY (area_id) REFERENCES areas(id)
);

-- Ke hoach chay lap lai: tuyen + gio + cac thu trong tuan + xe. Sinh chuyen DU KIEN (PLANNED) 14 ngay toi;
-- khach chi thay khi tai xe xac nhan chay.
CREATE TABLE schedules (
    id             BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    driver_id      BIGINT NOT NULL,
    route_id       BIGINT NOT NULL,
    vehicle_id     BIGINT NOT NULL,
    departure_time TIME   NOT NULL,
    days_of_week   INT    NOT NULL DEFAULT 127,   -- bit0 = Thu 2 ... bit6 = Chu nhat; 127 = hang ngay
    active         BOOLEAN NOT NULL DEFAULT TRUE,
    FOREIGN KEY (driver_id) REFERENCES drivers(id),
    FOREIGN KEY (route_id) REFERENCES routes(id),
    FOREIGN KEY (vehicle_id) REFERENCES vehicles(id)
);

-- Ngay nghi cua tai xe (ca ngay khong chay) hoac cua 1 xe (bao duong, dang kiem).
CREATE TABLE off_days (
    id         BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    driver_id  BIGINT NOT NULL,
    vehicle_id BIGINT,                         -- null = tai xe nghi; co gia tri = xe nay nghi
    from_date  DATE NOT NULL,
    to_date    DATE NOT NULL,
    reason     VARCHAR(255),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_off_days (driver_id, from_date, to_date)
);

-- Chuyen cu the.
--   PLANNED    du kien (sinh tu ke hoach), khach KHONG thay
--   OPEN       tai xe da xac nhan chay -> khach tim thay va dat cho
--   PICKING_UP tai xe dang di don khach (khong nhan them)
--   RUNNING    dang chay, COMPLETED, CANCELLED
CREATE TABLE trips (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    driver_id       BIGINT NOT NULL,
    route_id        BIGINT NOT NULL,
    vehicle_id      BIGINT NOT NULL,
    schedule_id     BIGINT,                      -- null = chuyen dang le
    departure_time  DATETIME(6) NOT NULL,        -- UTC, gio bat dau don khach
    seat_count      INT NOT NULL,
    seat_price      DECIMAL(12,0) NOT NULL,
    whole_car_price DECIMAL(12,0),
    status          VARCHAR(20) NOT NULL DEFAULT 'PLANNED',
    confirmed_at    DATETIME(6),
    note            VARCHAR(500),
    UNIQUE (schedule_id, departure_time),
    INDEX idx_trips_status_departure (status, departure_time),
    INDEX idx_trips_driver_departure (driver_id, departure_time),
    FOREIGN KEY (driver_id) REFERENCES drivers(id),
    FOREIGN KEY (route_id) REFERENCES routes(id),
    FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    FOREIGN KEY (schedule_id) REFERENCES schedules(id)
);
-- id chuyen moi bat dau tu 1000: khong trung kho ghe cua chuyen xe khach cu ben booking-service
ALTER TABLE trips AUTO_INCREMENT = 1000;

-- Dat xe THEO YEU CAU (chuyen don le): khach dang yeu cau khi khong co chuyen phu hop,
-- tai xe tu xem va bam NHAN (khong ghep tu dong). Thanh toan tien mat cho tai xe.
CREATE TABLE ride_requests (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    contact_name    VARCHAR(100) NOT NULL,
    contact_phone   VARCHAR(20)  NOT NULL,
    pickup_area_id  BIGINT NOT NULL,
    pickup_address  VARCHAR(300) NOT NULL,
    dropoff_area_id BIGINT NOT NULL,
    dropoff_address VARCHAR(300) NOT NULL,
    departure_time  DATETIME(6) NOT NULL,       -- gio khach muon duoc don (UTC)
    passengers      INT NOT NULL,
    private_car     BOOLEAN NOT NULL,           -- true = bao xe (di rieng), false = chap nhan di ghep
    distance_km     DOUBLE NOT NULL,
    price           DECIMAL(12,0) NOT NULL,     -- gia khach dong y tra (goi y tu he thong, khach co the tang)
    note            VARCHAR(500),
    status          VARCHAR(20) NOT NULL DEFAULT 'OPEN',   -- OPEN, ACCEPTED, PICKED_UP, COMPLETED, CANCELLED, EXPIRED
    driver_id       BIGINT,
    vehicle_id      BIGINT,
    accepted_at     DATETIME(6),
    cancel_reason   VARCHAR(100),
    created_ip      VARCHAR(64),
    created_at      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version         BIGINT NOT NULL DEFAULT 0,  -- 2 tai xe cung bam nhan -> chi 1 nguoi thang
    INDEX idx_rr_status_time (status, departure_time),
    INDEX idx_rr_user (user_id, created_at),
    INDEX idx_rr_driver (driver_id, departure_time),
    FOREIGN KEY (pickup_area_id) REFERENCES areas(id),
    FOREIGN KEY (dropoff_area_id) REFERENCES areas(id),
    FOREIGN KEY (driver_id) REFERENCES drivers(id),
    FOREIGN KEY (vehicle_id) REFERENCES vehicles(id)
);
